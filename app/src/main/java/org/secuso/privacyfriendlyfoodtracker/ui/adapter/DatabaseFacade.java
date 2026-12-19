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
package org.secuso.privacyfriendlyfoodtracker.ui.adapter;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import org.secuso.privacyfriendlyfoodtracker.database.ApplicationDatabase;
import org.secuso.privacyfriendlyfoodtracker.database.ConsumedEntrieAndProductDao;
import org.secuso.privacyfriendlyfoodtracker.database.ConsumedEntrieAndProductDao.DateCalories;
import org.secuso.privacyfriendlyfoodtracker.database.ConsumedEntries;
import org.secuso.privacyfriendlyfoodtracker.database.ConsumedEntriesDao;
import org.secuso.privacyfriendlyfoodtracker.database.Product;
import org.secuso.privacyfriendlyfoodtracker.database.ProductDao;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Database access functions. Writes run one at a time on a background thread.
 *
 * @author Simon Reinkemeier, Andre Lutz
 */
public class DatabaseFacade {

    private static final String TAG = "DatabaseFacade";
    private static final int AUTO_GENERATED_ID = 0;
    private static final String NO_BARCODE = "";

    private static final ExecutorService WRITE_EXECUTOR = Executors.newSingleThreadExecutor();

    private final ProductDao productDao;
    private final ConsumedEntriesDao consumedEntriesDao;
    private final ConsumedEntrieAndProductDao consumedEntrieAndProductDao;

    public DatabaseFacade(Context context) throws Exception {
        ApplicationDatabase database = ApplicationDatabase.getInstance(context);
        this.productDao = database.getProductDao();
        this.consumedEntriesDao = database.getConsumedEntriesDao();
        this.consumedEntrieAndProductDao = database.getConsumedEntriesAndProductDao();
    }

    /**
     * Inserts a new consumed entry, creating its product if it does not exist yet.
     *
     * @param amount the amount in grams
     * @param date   the consumption date
     * @param name   the product name
     * @param energy the energy in kCal per 100g
     */
    public void insertEntry(int amount, Date date, String name, float energy) {
        WRITE_EXECUTOR.execute(() -> {
            Product product = findOrCreateProduct(name, energy);
            consumedEntriesDao.insert(
                    new ConsumedEntries(AUTO_GENERATED_ID, amount, toSqlDate(date), name, product.id));
        });
    }

    public void deleteEntryById(int id) {
        WRITE_EXECUTOR.execute(() -> {
            ConsumedEntries entry = findEntry(id);
            if (entry != null) {
                consumedEntriesDao.delete(entry);
            }
        });
    }

    public void editEntryById(int id, int newAmount) {
        WRITE_EXECUTOR.execute(() -> {
            ConsumedEntries entry = findEntry(id);
            if (entry != null) {
                entry.amount = newAmount;
                consumedEntriesDao.update(entry);
            }
        });
    }

    public List<Product> findMostCommonProducts() {
        List<Product> products = new ArrayList<>();
        try {
            for (int productId : consumedEntriesDao.findMostCommonProducts()) {
                products.add(productDao.findProductById(productId));
            }
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not load the most common products", e);
        }
        return products;
    }

    public List<Product> findProductsByName(String searchTerm) {
        return productDao.findProductsByName("%" + searchTerm + "%");
    }

    public LiveData<List<DatabaseEntry>> getConsumedEntriesForDay(Date date) {
        return consumedEntrieAndProductDao.findConsumedEntriesForDate(toSqlDate(date));
    }

    /**
     * Returns the calories (kCal) of the whole period.
     */
    public int getTotalCalories(Date startDate, Date endDate) {
        List<DateCalories> total =
                consumedEntrieAndProductDao.getCaloriesPeriod(toSqlDate(startDate), toSqlDate(endDate));
        return total.isEmpty() ? 0 : total.get(0).calories;
    }

    /**
     * Returns the calories (kCal) of each day of the period that has at least one entry.
     */
    public List<DateCalories> getCaloriesPerDay(Date startDate, Date endDate) {
        return consumedEntrieAndProductDao.getCaloriesPerDayinPeriod(toSqlDate(startDate), toSqlDate(endDate));
    }

    private Product findOrCreateProduct(String name, float energy) {
        List<Product> products = productDao.findExistingProducts(name, energy, NO_BARCODE);
        if (products.isEmpty()) {
            productDao.insert(new Product(AUTO_GENERATED_ID, name, energy, NO_BARCODE));
            products = productDao.findExistingProducts(name, energy, NO_BARCODE);
        }
        return products.get(0);
    }

    /** Returns the entry with the given id, or null if there is none. */
    private ConsumedEntries findEntry(int id) {
        List<ConsumedEntries> entries = consumedEntriesDao.findConsumedEntriesById(id);
        return entries.size() == 1 ? entries.get(0) : null;
    }

    private static java.sql.Date toSqlDate(Date date) {
        return new java.sql.Date(date.getTime());
    }
}
