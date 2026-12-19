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
package org.secuso.privacyfriendlyfoodtracker.network;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Creates the open food facts api service to send out network requests to the web-api.
 *
 * @author Andre Lutz
 */
public class ApiManager implements IApiManager {

    private static final String BASE_URL_FORMAT = "https://%s.openfoodfacts.org/";
    private static final String WORLDWIDE = "world";

    private static final ApiManager INSTANCE = new ApiManager();

    private final Map<String, ProductApiService> servicesByCountry = new HashMap<>();

    public static ApiManager getInstance() {
        return INSTANCE;
    }

    private ApiManager() {
    }

    /**
     * Returns the api service for the country set on the device (worldwide if none is set).
     */
    @Override
    public ProductApiService getProductApiService() {
        return getProductApiService(deviceCountryCode());
    }

    /**
     * Returns the api service for the given country.
     *
     * @param countryCode the country whose products are searched, e.g. "de", or "world" for all
     */
    @Override
    public ProductApiService getProductApiService(String countryCode) {
        ProductApiService service = servicesByCountry.get(countryCode);
        if (service == null) {
            service = createProductApiService(countryCode);
            servicesByCountry.put(countryCode, service);
        }
        return service;
    }

    private static String deviceCountryCode() {
        // TODO: check if it supported -> https://world.openfoodfacts.org/data/taxonomies/countries.json
        String countryCode = Locale.getDefault().getCountry();
        return countryCode.isEmpty() ? WORLDWIDE : countryCode;
    }

    private static ProductApiService createProductApiService(String countryCode) {
        return new Retrofit.Builder()
                .baseUrl(String.format(BASE_URL_FORMAT, countryCode))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ProductApiService.class);
    }
}
