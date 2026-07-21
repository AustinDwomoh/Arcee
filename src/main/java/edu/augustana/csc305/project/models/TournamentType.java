package edu.augustana.csc305.project.models;

 public enum TournamentType {
        KNOCKOUT("Knockout"),
        ROUND_ROBIN("Round Robin");

        private final String displayName;

        TournamentType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
        
        public static TournamentType fromString(String text) {
            for (TournamentType type : TournamentType.values()) {
                if (type.displayName.equalsIgnoreCase(text)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("No constant with text " + text + " found");
        }
    }
