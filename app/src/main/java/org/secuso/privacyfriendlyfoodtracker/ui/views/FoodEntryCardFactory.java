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
package org.secuso.privacyfriendlyfoodtracker.ui.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;

import org.secuso.privacyfriendlyfoodtracker.R;
import org.secuso.privacyfriendlyfoodtracker.ui.adapter.DatabaseEntry;

import java.util.Locale;

/**
 * Builds the card that shows a consumed entry. The entry is stored as the tag of the card.
 */
public class FoodEntryCardFactory {

    private static final int MARGIN = 20;
    private static final int NAME_TO_CALORIES_MARGIN = 40;
    private static final int CARD_MIN_HEIGHT = 40;
    private static final int CARD_PADDING = 10;

    private final Context context;

    public FoodEntryCardFactory(Context context) {
        this.context = context;
    }

    public CheckableCardView createCard(DatabaseEntry entry) {
        CheckableCardView card = createEmptyCard();
        card.setTag(entry);
        card.addView(createContent(entry));
        return card;
    }

    private CheckableCardView createEmptyCard() {
        CheckableCardView card = new CheckableCardView(context);
        card.setCardBackgroundColor(
                ContextCompat.getColorStateList(context, R.color.selector_card_view_colors));
        card.setId(View.generateViewId());
        card.setMinimumWidth(LinearLayout.LayoutParams.MATCH_PARENT);
        card.setMinimumHeight(CARD_MIN_HEIGHT);
        card.setContentPadding(CARD_PADDING, CARD_PADDING, CARD_PADDING, CARD_PADDING);
        card.setUseCompatPadding(true);
        card.setClickable(true);
        addRippleEffect(card);
        return card;
    }

    private void addRippleEffect(CheckableCardView card) {
        TypedArray attributes =
                context.obtainStyledAttributes(new int[]{android.R.attr.selectableItemBackground});
        card.setForeground(attributes.getDrawable(0));
        attributes.recycle();
    }

    private ConstraintLayout createContent(DatabaseEntry entry) {
        TextView name = createLargeText(entry.name);
        TextView calories = createLargeText(
                String.format(Locale.ENGLISH, "%.2f kCal", entry.getConsumedCalories()));
        TextView amount = createText(entry.amount + "g");
        TextView energy = createText(String.format(Locale.ENGLISH, "   %.2f kCal/100g", entry.energy));

        ConstraintLayout content = new ConstraintLayout(context);
        content.addView(name);
        content.addView(calories);
        content.addView(amount);
        content.addView(energy);

        ConstraintSet constraints = new ConstraintSet();
        placeFirstRow(constraints, name.getId(), calories.getId());
        placeSecondRow(constraints, name.getId(), energy.getId(), amount.getId());
        constraints.applyTo(content);
        return content;
    }

    private TextView createText(String text) {
        TextView view = new TextView(context);
        view.setId(View.generateViewId()); // the constraints refer to the views by id
        view.setText(text);
        return view;
    }

    private TextView createLargeText(String text) {
        TextView view = createText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                context.getResources().getDimension(R.dimen.slide_actions));
        return view;
    }

    /** Name on the left, calories on the right. */
    private static void placeFirstRow(ConstraintSet set, int name, int calories) {
        connectToParent(set, name, ConstraintSet.LEFT);
        connectToParent(set, name, ConstraintSet.TOP);
        set.connect(name, ConstraintSet.RIGHT, calories, ConstraintSet.LEFT, NAME_TO_CALORIES_MARGIN);
        set.constrainDefaultHeight(name, ConstraintSet.MATCH_CONSTRAINT_WRAP);

        connectToParent(set, calories, ConstraintSet.RIGHT);
        connectToParent(set, calories, ConstraintSet.TOP);
        set.constrainWidth(calories, ConstraintSet.WRAP_CONTENT);
        set.constrainDefaultHeight(calories, ConstraintSet.MATCH_CONSTRAINT_WRAP);
        set.constrainDefaultWidth(calories, ConstraintSet.MATCH_CONSTRAINT_WRAP);
    }

    /** Below the name: energy on the left, amount on the right. */
    private static void placeSecondRow(ConstraintSet set, int name, int energy, int amount) {
        placeBelow(set, energy, name);
        connectToParent(set, energy, ConstraintSet.LEFT);
        placeBelow(set, amount, name);
        connectToParent(set, amount, ConstraintSet.RIGHT);
    }

    private static void placeBelow(ConstraintSet set, int view, int viewAbove) {
        set.constrainWidth(view, ConstraintSet.WRAP_CONTENT);
        set.constrainHeight(view, ConstraintSet.WRAP_CONTENT);
        set.connect(view, ConstraintSet.TOP, viewAbove, ConstraintSet.BOTTOM, MARGIN);
        connectToParent(set, view, ConstraintSet.BOTTOM);
    }

    private static void connectToParent(ConstraintSet set, int view, int side) {
        set.connect(view, side, ConstraintSet.PARENT_ID, side, MARGIN);
    }
}
