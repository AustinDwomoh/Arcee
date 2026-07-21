package edu.augustana.csc305.project.models;
 public enum Role {
        PLAYER("player"),
        STUDENT("student"),
        REFEREE("referee"),
        COACH("coach"),
        ORGANIZER("organizer");

        private String value;

        Role(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public static Role fromString(String text) {
            for (Role r : Role.values()) {
                if (r.value.equalsIgnoreCase(text)) {
                    return r;
                }
            }
            throw new IllegalArgumentException("No constant with text " + text + " found");
        }
    } 
    