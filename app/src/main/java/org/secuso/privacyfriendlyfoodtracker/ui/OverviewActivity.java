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

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import org.secuso.privacyfriendlyfoodtracker.R;
import org.secuso.privacyfriendlyfoodtracker.ui.adapter.DatabaseEntry;
import org.secuso.privacyfriendlyfoodtracker.ui.viewmodels.OverviewViewModel;
import org.secuso.privacyfriendlyfoodtracker.ui.views.CheckableCardView;
import org.secuso.privacyfriendlyfoodtracker.ui.views.FoodEntryCardFactory;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The overview of the entries consumed on one day.
 *
 * @author Simon Reinkemeier
 */
public class OverviewActivity extends AppCompatActivity {

    private static final String EXTRA_DATE = "DATE";
    private static final String DATE_PATTERN = "dd.MM.yyyy";
    private static final int MAX_AMOUNT_DIGITS = 5;

    private final FoodEntryCardFactory cardFactory = new FoodEntryCardFactory(this);
    private OverviewViewModel viewModel;
    private Date date;
    /** While at least one card is selected, the user can delete instead of add. */
    private int selectedCards = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_overview);
        setSupportActionBar(findViewById(R.id.toolbarOverview));
        showBackButton();
        setUpFloatingActionButtons();

        date = new Date(getIntent().getLongExtra(EXTRA_DATE, System.currentTimeMillis()));
        viewModel = new ViewModelProvider(this).get(OverviewViewModel.class);
        viewModel.init(date);
        viewModel.getList().observe(this, this::showEntries);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        getMenuInflater().inflate(R.menu.overview_actionbar, menu);
        boolean isDeleting = selectedCards > 0;
        setAvailable(menu.findItem(R.id.action_cancel_deletion), isDeleting);
        setAvailable(menu.findItem(R.id.action_confirm_deletion), isDeleting);
        getSupportActionBar().setTitle(
                isDeleting ? R.string.delete_entry_prompt : R.string.title_activity_overview);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_cancel_deletion) {
            unselectAllCards();
            leaveDeletionMode();
        } else if (itemId == R.id.action_confirm_deletion) {
            deleteSelectedCards();
            leaveDeletionMode();
        } else {
            finish();
        }
        return true;
    }

    private static void setAvailable(MenuItem item, boolean isAvailable) {
        item.setVisible(isAvailable);
        item.setEnabled(isAvailable);
    }

    private void showBackButton() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setUpFloatingActionButtons() {
        findViewById(R.id.addFoodItem).setOnClickListener(view -> openAddFoodScreen());
        findViewById(R.id.cancelDeleteFoodItem).setOnClickListener(view -> unselectAllCards());
        findViewById(R.id.deleteFoodItem).setOnClickListener(view -> {
            deleteSelectedCards();
            leaveDeletionMode();
        });
    }

    private void openAddFoodScreen() {
        Intent intent = new Intent(this, BaseAddFoodActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(EXTRA_DATE, date.getTime());
        startActivity(intent);
    }

    private void showEntries(List<DatabaseEntry> entries) {
        showTotalCalories(entries);
        showCards(entries);
    }

    private void showTotalCalories(List<DatabaseEntry> entries) {
        BigDecimal totalCalories = BigDecimal.ZERO;
        for (DatabaseEntry entry : entries) {
            totalCalories = totalCalories.add(BigDecimal.valueOf(entry.getConsumedCalories()));
        }
        String formattedDate = new SimpleDateFormat(DATE_PATTERN).format(date);
        TextView heading = findViewById(R.id.overviewHeading);
        heading.setText(String.format(Locale.ENGLISH, "   %s: %.2f %s",
                formattedDate, totalCalories, getString(R.string.total_calories)));
    }

    private void showCards(List<DatabaseEntry> entries) {
        ViewGroup cardList = getCardList();
        cardList.removeAllViews();
        for (DatabaseEntry entry : entries) {
            CheckableCardView card = cardFactory.createCard(entry);
            card.setOnLongClickListener(view -> {
                updateSelection();
                return true;
            });
            card.setOnClickListener(view -> onCardClicked(card, entry));
            cardList.addView(card);
        }
    }

    private void onCardClicked(CheckableCardView card, DatabaseEntry entry) {
        if (selectedCards > 0) {
            toggle(card);
            updateSelection();
        } else {
            showEditDialog(entry);
        }
    }

    private void showEditDialog(DatabaseEntry entry) {
        EditText amountField = new EditText(this);
        amountField.setText(String.valueOf(entry.amount));
        amountField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_AMOUNT_DIGITS)});
        amountField.setInputType(InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_entry)
                .setView(amountField)
                .setPositiveButton(R.string.save, (dialog, button) ->
                        saveAmount(entry.id, amountField.getText().toString()))
                .setNegativeButton(R.string.decline, null)
                .show();
    }

    private void saveAmount(int entryId, String amount) {
        if (!amount.isEmpty()) {
            viewModel.editEntryById(entryId, Integer.parseInt(amount));
        }
    }

    private void deleteSelectedCards() {
        ViewGroup cardList = getCardList();
        for (CheckableCardView card : getSelectedCards()) {
            DatabaseEntry entry = (DatabaseEntry) card.getTag();
            viewModel.deleteEntryById(entry.id);
            cardList.removeView(card);
        }
    }

    private void unselectAllCards() {
        for (CheckableCardView card : getSelectedCards()) {
            toggle(card);
        }
    }

    private static void toggle(CheckableCardView card) {
        card.toggle();
        card.refreshDrawableState();
    }

    /** Recounts the selected cards and swaps the buttons when the selection starts or ends. */
    private void updateSelection() {
        int previouslySelected = selectedCards;
        selectedCards = getSelectedCards().size();
        if (selectedCards == 0 || previouslySelected == 0) {
            toggleDeletionButton();
        }
    }

    private void leaveDeletionMode() {
        selectedCards = 0;
        toggleDeletionButton();
    }

    private void toggleDeletionButton() {
        View addButton = findViewById(R.id.addFoodItem);
        View deleteButton = findViewById(R.id.deleteFoodItem);
        boolean isDeleting = deleteButton.getVisibility() == View.VISIBLE;
        addButton.setVisibility(isDeleting ? View.VISIBLE : View.GONE);
        deleteButton.setVisibility(isDeleting ? View.GONE : View.VISIBLE);
    }

    private List<CheckableCardView> getSelectedCards() {
        ViewGroup cardList = getCardList();
        List<CheckableCardView> selected = new ArrayList<>();
        for (int i = 0; i < cardList.getChildCount(); i++) {
            View child = cardList.getChildAt(i);
            if (child instanceof CheckableCardView && ((CheckableCardView) child).isChecked()) {
                selected.add((CheckableCardView) child);
            }
        }
        return selected;
    }

    private ViewGroup getCardList() {
        return findViewById(R.id.DailyList);
    }
}
