## ARCEE

ARCEE is a simple JavaFX app for managing volleyball tournaments. It includes basic dashboards for different roles, team and match views, and a small SQLite-backed controller layer.


## Project structure
- `src/main/java/edu/augustana/csc305/project/`
  - `controller/` – DB and app controllers 
      - `Auth.java` - Entry point and determines which dashboard to serve, Plain password check
      - `DatabaseConnection` - makes sure db exist and establish the connection with it
      - `CourtDB` - A db script that manages the court models interaction with with the db
      - `TeamDB` - The team db script
      - `TournamentDB`- The tournament db script
      - `UserDB` - User DB script
      - `TournamentController` - In charge of tour creation update and and any other functionality outside of the db
  - `models/` – Core domain classes
      - `User.java` – Base class for all users
      - `Role.java` – Enum for user roles (PLAYER, COACH, REFEREE, ORGANIZER, STUDENT)
      - `Student.java` – Subclass of User for student participants
      - `Coach.java` – Subclass of User for coaches
      - `Referee.java` – Subclass of User for referees
      - `Organizer.java` – Subclass of User for tournament organizers
      - `Team.java` – Represents a team and its members
      - `Tournament.java` – Tournament entity
      - `TournamentType.java` – Enum for tournament format (KNOCKOUT, ROUND_ROBIN)
      - `Court.java` – Physical/virtual match court
      - `Matches.java` – Individual match
      - `Stats.java` – Player/team statistics
      - `StatType.java` – Enum for statistic types (points, assists, etc.)
  - `views/` – JavaFX UI screens
      - `Screens.java` – Main navigation manager; handles scene switching and session state
      - `LandingScreen.java` – Welcome/landing pages
      - `OrganizerDashboard.java` – Organizer dashboard
      - `PlayerDashboard.java` – Player dashboard
      - `CoachDashboard.java` – Coach dashboard
      - `StudentDashboard.java` – Student dashboard
      - `RefereeDashboard.java` – Referee dashboard
      - `GuestDashboard.java` – Guest/fallback dashboard ...never reached or used
      - `createTourScreen.java` – Create new tournaments
      - `TeamsView.java` – List of teams with clickable cards(yet to implement clickability)
      - `Login.java` - Displays login forms     
      - `Signup.java` - Displays Signup forms
  - `images/` - The image folder




