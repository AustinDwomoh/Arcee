package edu.augustana.csc305.project.controller;

import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;

import edu.augustana.csc305.project.controller.DatabaseConnection.DbResponse;

public class NotificationScheduler {

    private static Scheduler scheduler; // to stop it later if needed

    public static void startScheduler() {
        try {
            // Create scheduler instance
            scheduler = StdSchedulerFactory.getDefaultScheduler();
            scheduler.start();

            // Define job to run
            JobDetail job = JobBuilder.newJob(NotificationJob.class)
                    .withIdentity("notifyJob", "notifications")
                    .build();

            // Trigger: runs every minute (adjust later)
            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity("notifyTrigger", "notifications")
                    .startNow() // <--- run first execution immediately
                    .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                            .withIntervalInMinutes(5)
                            .repeatForever())
                    .build();

            scheduler.scheduleJob(job, trigger);
            System.out.println("Notification Scheduler started...");

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("❌ Failed to start Notification Scheduler");
        }
    }

    public static void stopScheduler() {
        try {
            if (scheduler != null) {
                scheduler.shutdown();
                System.out.println("🛑 Notification Scheduler stopped.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // JOB CLASS
    public static class NotificationJob implements Job {
        @Override
        public void execute(JobExecutionContext context) {
            System.out.println("Checking notifications at: " + java.time.LocalDateTime.now());

            try {
                // Call RPC
                DbResponse result = DatabaseConnection.rpc("get_coach_upcoming_matches", null);

                // Parse response body to JSON array
                JsonArray coaches = JsonParser.parseString(result.body).getAsJsonArray();

                Resend resend = new Resend(DatabaseConnection.getResendKey());

                // max 2 req/sec, so be safe and send ~1/sec
                final long DELAY_MS = 1000;

                for (JsonElement elem : coaches) {
                    JsonObject coach = elem.getAsJsonObject();

                    String email = coach.get("coach_email").getAsString();
                    JsonArray matches = coach.getAsJsonArray("matches");

                    if (matches != null && matches.size() > 0) {

                        StringBuilder html = new StringBuilder();
                        html.append("<h2>Upcoming Matches This Week</h2>");
                        html.append("<p>You have ").append(matches.size()).append(" scheduled:</p>");
                        html.append("<ul>");

                        for (JsonElement el : matches) {
                            JsonObject match = el.getAsJsonObject();

                            String date = match.get("date").getAsString();
                            String time = match.get("time").getAsString();
                            String teamA = match.get("team_a").getAsString();
                            String teamB = match.get("team_b").getAsString();

                            html.append("<li>")
                                    .append("<strong>")
                                    .append(date)
                                    .append(" @ ")
                                    .append(time)
                                    .append("</strong>")
                                    .append(" — ")
                                    .append(teamA)
                                    .append(" vs ")
                                    .append(teamB)
                                    .append("</li>");
                        }

                        html.append("</ul>");
                        html.append("<p>Good luck!</p>");

                        System.out.println("📨 Sending reminder to " + email);

                        CreateEmailOptions params = CreateEmailOptions.builder()
                                .from("noreply@austindwomoh.xyz")
                                .to(email)
                                .subject("Upcoming Matches Reminder")
                                .html(html.toString())
                                .build();

                        try {
                            CreateEmailResponse response = resend.emails().send(params);
                            System.out.println("Resend email sent: " + response.getId());

                           
                            try {
                                Thread.sleep(DELAY_MS);
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                                System.err.println("Sleep interrupted while rate-limiting");
                            }

                        } catch (ResendException e) {
                            System.err.println("Failed to send email to " + email + " - " + e.getMessage());

                            // If it's 429, back off a bit more
                            if (e.getStatusCode() == 429) {
                                try {
                                    Thread.sleep(2000); // cool down after hitting limit
                                } catch (InterruptedException ie) {
                                    Thread.currentThread().interrupt();
                                }
                            }
                        }
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("❌ Error during notification job execution");
            }
        }
    }

}
