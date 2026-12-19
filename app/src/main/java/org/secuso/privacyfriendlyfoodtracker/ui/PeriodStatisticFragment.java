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

import static org.secuso.privacyfriendlyfoodtracker.ui.helper.MathHelper.round;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.jjoe64.graphview.GraphView;
import com.jjoe64.graphview.helper.DateAsXAxisLabelFormatter;
import com.jjoe64.graphview.series.DataPoint;
import com.jjoe64.graphview.series.LineGraphSeries;

import org.secuso.privacyfriendlyfoodtracker.R;
import org.secuso.privacyfriendlyfoodtracker.database.ConsumedEntrieAndProductDao.DateCalories;
import org.secuso.privacyfriendlyfoodtracker.ui.adapter.DatabaseFacade;
import org.secuso.privacyfriendlyfoodtracker.ui.helper.DateHelper;
import org.secuso.privacyfriendlyfoodtracker.ui.viewmodels.SharedStatisticViewModel;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Shows the calories of a period (graph and daily average) and lets the user move between periods.
 * Subclasses only say how long the period is.
 *
 * @author Andre Lutz
 */
public abstract class PeriodStatisticFragment extends Fragment {

    private static final String TAG = "PeriodStatistic";
    private static final int AXIS_TEXT_SIZE = 40;
    private static final int AXIS_LABEL_ANGLE = 135;

    private SharedStatisticViewModel viewModel;
    private View rootView;
    private TextView averageView;
    private TextView periodView;
    @Nullable
    private DatabaseFacade databaseFacade;

    /**
     * Moves the given date by a number of periods (negative to go back).
     */
    protected abstract Date shiftByPeriods(Date date, int periods);

    protected abstract int countDays(Date startDate, Date endDate);

    /**
     * Hook for subclasses that need to change how the graph looks.
     */
    protected void customizeGraph(GraphView graph) {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_month_statistic, container, false);
        viewModel = new ViewModelProvider(getActivity()).get(SharedStatisticViewModel.class);
        databaseFacade = openDatabase();
        averageView = rootView.findViewById(R.id.periodCalories1);

        setUpPeriodNavigation();
        updateStatistic();
        viewModel.getLiveCalendar().observe(getViewLifecycleOwner(), calendar -> {
            showPeriod(calendar.getTime());
            updateStatistic();
        });
        return rootView;
    }

    @Nullable
    private DatabaseFacade openDatabase() {
        try {
            return new DatabaseFacade(getActivity().getApplicationContext());
        } catch (Exception e) { // the facade constructor declares Exception
            Log.e(TAG, "Could not open the database", e);
            return null;
        }
    }

    private void setUpPeriodNavigation() {
        periodView = rootView.findViewById(R.id.datepicker);
        periodView.setText(DateHelper.dateToString(viewModel.getDate()));
        periodView.setOnClickListener(view -> showDatePicker());
        rootView.findViewById(R.id.left_arrow).setOnClickListener(view -> moveToPeriod(-1));
        rootView.findViewById(R.id.right_arrow).setOnClickListener(view -> moveToPeriod(+1));
    }

    private void showDatePicker() {
        Calendar current = viewModel.getCalendar();
        new DatePickerDialog(getActivity(),
                (picker, year, month, day) -> viewModel.setDate(day, month, year),
                current.get(Calendar.YEAR),
                current.get(Calendar.MONTH),
                current.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void moveToPeriod(int periods) {
        viewModel.setCalendarWithDateObj(shiftByPeriods(viewModel.getDate(), periods));
    }

    private void showPeriod(Date endDate) {
        String lineBreak = System.lineSeparator();
        Date startDate = shiftByPeriods(viewModel.getDate(), -1);
        periodView.setText(DateHelper.dateToString(startDate)
                + lineBreak + " - " + lineBreak
                + DateHelper.dateToString(endDate));
    }

    private void updateStatistic() {
        if (databaseFacade == null) {
            return;
        }
        Date startDate = DateHelper.changeDateTimeToMidnight(shiftByPeriods(viewModel.getDate(), -1));
        Date endDate = DateHelper.changeDateTimeToMidnight(shiftByPeriods(viewModel.getDate(), 0));
        try {
            showAverage(databaseFacade.getTotalCalories(startDate, endDate), countDays(startDate, endDate));
            showGraph(databaseFacade.getCaloriesPerDay(startDate, endDate), startDate, endDate);
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not update the statistic", e);
        }
    }

    private void showAverage(int totalCalories, int days) {
        float averageCalories = (float) totalCalories / days;
        averageView.setText(round(averageCalories, 0).toString());
    }

    private void showGraph(List<DateCalories> caloriesPerDay, Date startDate, Date endDate) {
        GraphView graph = rootView.findViewById(R.id.graph);
        graph.addSeries(new LineGraphSeries<>(toDataPoints(caloriesPerDay)));

        graph.getViewport().setMinX(startDate.getTime());
        graph.getViewport().setMaxX(endDate.getTime());
        graph.getViewport().setXAxisBoundsManual(true);
        graph.getViewport().setScrollable(true);

        graph.getGridLabelRenderer().setLabelFormatter(new DateAsXAxisLabelFormatter(getActivity()));
        graph.getGridLabelRenderer().setHumanRounding(false, true);
        graph.getGridLabelRenderer().setTextSize(AXIS_TEXT_SIZE);
        graph.getGridLabelRenderer().setHorizontalLabelsAngle(AXIS_LABEL_ANGLE);
        customizeGraph(graph);
    }

    private static DataPoint[] toDataPoints(List<DateCalories> caloriesPerDay) {
        DataPoint[] points = new DataPoint[caloriesPerDay.size()];
        for (int i = 0; i < points.length; i++) {
            DateCalories day = caloriesPerDay.get(i);
            points[i] = new DataPoint(day.date.getTime(), day.calories);
        }
        return points;
    }
}
