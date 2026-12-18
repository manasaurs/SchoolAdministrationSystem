package com.school.view;

/**
 * Implemented by module panels so they refresh live data from MySQL when opened.
 */
public interface RefreshablePanel {
    void refreshData();
}
