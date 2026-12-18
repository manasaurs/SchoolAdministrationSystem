package com.school.view.components;

import com.toedter.calendar.JDateChooser;

import java.awt.Dimension;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * Helper for JCalendar JDateChooser conversion to/from java.time.LocalDate.
 */
public final class DatePickerUtil {

    private DatePickerUtil() {
    }

    public static JDateChooser createDateChooser(LocalDate initialDate) {
        JDateChooser chooser = new JDateChooser();
        chooser.setDateFormatString("yyyy-MM-dd");
        chooser.setPreferredSize(new Dimension(160, 30));
        if (initialDate != null) {
            setLocalDate(chooser, initialDate);
        }
        return chooser;
    }

    public static LocalDate getLocalDate(JDateChooser chooser) {
        Date d = chooser.getDate();
        if (d == null) {
            return null;
        }
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void setLocalDate(JDateChooser chooser, LocalDate date) {
        if (date == null) {
            chooser.setDate(null);
        } else {
            chooser.setDate(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        }
    }
}
