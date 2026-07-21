package edu.augustana.csc305.project.views;
/**
    * An interface for views that can refresh their content.
    * Implementing classes should provide logic to update their displayed data.
    * This interface is used to ensure that views can be refreshed when data changes.
    * So use it places where data can change upon reversing to a screen.
 */
 public interface Refreshable {
        void refresh();
    }
