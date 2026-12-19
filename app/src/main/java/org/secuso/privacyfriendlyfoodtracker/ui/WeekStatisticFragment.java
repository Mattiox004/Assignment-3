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

import com.jjoe64.graphview.GraphView;

import org.secuso.privacyfriendlyfoodtracker.ui.helper.DateHelper;

import java.util.Date;

/**
 * Contains the statistic for a week.
 *
 * @author Andre Lutz
 */
public class WeekStatisticFragment extends PeriodStatisticFragment {

    private static final int DAYS_PER_WEEK = 7;

    @Override
    protected Date shiftByPeriods(Date date, int periods) {
        return DateHelper.changeWeek(date, periods);
    }

    @Override
    protected int countDays(Date startDate, Date endDate) {
        return DAYS_PER_WEEK;
    }

    @Override
    protected void customizeGraph(GraphView graph) {
        // one label per day: more do not fit
        graph.getGridLabelRenderer().setNumHorizontalLabels(DAYS_PER_WEEK);
    }
}
