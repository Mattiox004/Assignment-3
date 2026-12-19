/*
This file is part of Privacy friendly food tracker.

Privacy friendly food tracker is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

Privacy friendly food tracker is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with Privacy friendly food tracker.  If not, see <https://www.gnu.org/licenses/>.
*/
package org.secuso.privacyfriendlyfoodtracker.ui;

import org.secuso.privacyfriendlyfoodtracker.ui.helper.DateHelper;

import java.util.Date;

/**
 * Contains the statistic for a month.
 *
 * @author Andre Lutz
 */
public class MonthStatisticFragment extends PeriodStatisticFragment {

    private static final double MILLIS_PER_DAY = 24 * 60 * 60 * 1000;

    @Override
    protected Date shiftByPeriods(Date date, int periods) {
        return DateHelper.changeMonth(date, periods);
    }

    @Override
    protected int countDays(Date startDate, Date endDate) {
        // rounded, because days on which the clocks change last 23 or 25 hours
        return (int) Math.round((endDate.getTime() - startDate.getTime()) / MILLIS_PER_DAY);
    }
}
