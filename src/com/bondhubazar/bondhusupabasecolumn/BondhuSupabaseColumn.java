
package com.bondhubazar.bondhusupabasecolumn;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

import com.google.appinventor.components.annotations.*;
import com.google.appinventor.components.common.*;
import com.google.appinventor.components.runtime.*;
import com.google.appinventor.components.runtime.util.*;

import org.json.*;

import java.net.*;
import java.io.*;
import java.util.concurrent.*;

@Extension
@SimpleObject(external = true)
public class BondhuSupabaseColumn
        extends AndroidNonvisibleComponent {

    private final Activity activity;
    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private volatile String supabaseURL = "";
    private volatile String apiKey = "";

    private int timeout = 15000;

    public BondhuSupabaseColumn(
            ComponentContainer container) {

        super(container.$form());
        activity = container.$context();
    }

    // -------------------------------
    // CONNECTION
    // -------------------------------

    @SimpleFunction(description = "Set Supabase URL and API Key")
    public void SetSupabase(
            String url,
            String key) {

        supabaseURL = url.trim().replaceAll("/+$", "");
        apiKey = key.trim();
    }

    @SimpleFunction(description = "Set request timeout in milliseconds")
    public void SetTimeout(int milliseconds) {
        timeout = Math.max(1000, milliseconds);
    }

    // -------------------------------
    // READ COLUMN
    // -------------------------------

    @SimpleFunction(description = "Read a specific column using a filter")
    public void ReadColumn(
            String table,
            String column,
            String filterColumn,
            String filterValue) {

        readRequest(
                table,
                column,
                filterColumn,
                filterValue,
                "eq",
                1,
                0,
                "ReadColumn"
        );
    }

    @SimpleFunction(description = "Read all values from a column")
    public void ReadColumnList(
            String table,
            String column) {

        readRequest(
                table,
                column,
                "",
                "",
                "eq",
                1000,
                0,
                "ReadColumnList"
        );
    }

    // -------------------------------
    // FILTER DATA
    // -------------------------------

    @SimpleFunction(description = "Read filtered and sorted data")
    public void FilterData(
            String table,
            String columns,
            String filterColumn,
            String operator,
            String value,
            String orderBy,
            boolean ascending,
            int limit,
            int offset) {

        String op = operator.toLowerCase();

        String[] allowed = {
                "eq", "neq", "gt", "gte",
                "lt", "lte", "like", "ilike",
                "is"
        };

        boolean valid = false;

        for (String item : allowed) {
            if (item.equals(op)) {
                valid = true;
                break;
            }
        }

        if (!valid) {
            ErrorOccurred("FilterData",
                    "Invalid filter operator", 0);
            return;
        }

        executor.execute(() -> {
            try {
                String query = "select=" + encode(columns);

                if (!filterColumn.trim().isEmpty()) {
                    query += "&" + encode(filterColumn)
                            + "=" + encode(op + "." + value);
                }

                if (!orderBy.trim().isEmpty()) {
                    query += "&order=" + encode(orderBy
                            + (ascending ? ".asc" : ".desc"));
                }

                query += "&limit=" + Math.max(1, limit);
                query += "&offset=" + Math.max(0, offset);

                request(
                        "GET",
                        table,
                        query,
                        null,
                        "FilterData"
                );

            } catch (Exception e) {
                fail("FilterData", e.getMessage(), 0);
            }
        });
    }

    private void readRequest(
            String table,
            String column,
            String filterColumn,
            String filterValue,
            String operator,
            int limit,
            int offset,
            String operation) {

        executor.execute(() -> {
            try {
                String query =
                        "select=" + encode(column);

                if (!filterColumn.trim().isEmpty()) {
                    query += "&" + encode(filterColumn)
                            + "=" + encode(
                            operator + "." + filterValue);
                }

                query += "&limit=" + limit;
                query += "&offset=" + offset;

                String response = request(
                        "GET",
                        table,
                        query,
                        null,
                        operation
                );

                if (response != null) {
                    DataReceived(
                            table,
                            column,
                            response
                    );
                }

            } catch (Exception e) {
                fail(operation, e.getMessage(), 0);
            }
        });
    }

    // -------------------------------
    // UPDATE ONE COLUMN
    // -------------------------------

    @SimpleFunction(description = "Update one column using a filter")
    public void UpdateColumn(
            String table,
            String column,
            String value,
            String filterColumn,
            String filterValue) {

        try {
            JSONObject body = new JSONObject();

            body.put(column, parseValue(value));

            updateRequest(
                    table,
                    body,
                    filterColumn,
                    filterValue,
                    "UpdateColumn"
            );

        } catch (Exception e) {
            fail("UpdateColumn", e.getMessage(), 0);
        }
    }

    // -------------------------------
    // UPDATE MULTIPLE COLUMNS
    // -------------------------------

    @SimpleFunction(description = "Update multiple columns using JSON")
    public void UpdateMultipleColumns(
            String table,
            String json,
            String filterColumn,
            String filterValue) {

        try {
            JSONObject body = new JSONObject(json);

            updateRequest(
                    table,
                    body,
                    filterColumn,
                    filterValue,
                    "UpdateMultipleColumns"
            );

        } catch (Exception e) {
            fail("UpdateMultipleColumns",
                    e.getMessage(), 0);
        }
    }

    private void updateRequest(
            String table,
            JSONObject body,
            String filterColumn,
            String filterValue,
            String operation) {

        executor.execute(() -> {
            try {
                String query =
                        encode(filterColumn)
                        + "=" + encode("eq." + filterValue);

                request(
                        "PATCH",
                        table,
                        query,
                        body.toString(),
                        operation
                );

            } catch (Exception e) {
                fail(operation, e.getMessage(), 0);
            }
        });
    }

    // -------------------------------
    // INSERT ROW
    // -------------------------------

    @SimpleFunction(description = "Insert a new row using JSON")
    public void InsertRow(
            String table,
            String json) {

        executor.execute(() -> {
            try {
                new JSONObject(json);

                request(
                        "POST",
                        table,
                        "",
                        json,
                        "InsertRow"
                );

            } catch (Exception e) {
                fail("InsertRow", e.getMessage(), 0);
            }
        });
    }

    // -------------------------------
    // DELETE BY ID
    // -------------------------------

    @SimpleFunction(description = "Delete a row using ID")
    public void DeleteByID(
            String table,
            String idColumn,
            String idValue) {

        executor.execute(() -> {
            try {
                String query =
                        encode(idColumn)
                        + "=" + encode("eq." + idValue);

                request(
                        "DELETE",
                        table,
                        query,
                        null,
                        "DeleteByID"
                );

            } catch (Exception e) {
                fail("DeleteByID", e.getMessage(), 0);
            }
        });
    }

    // -------------------------------
    // HTTP REQUEST ENGINE
    // -------------------------------

    private String request(
            String method,
            String table,
            String query,
            String body,
            String operation) throws Exception {

        if (supabaseURL.isEmpty() || apiKey.isEmpty()) {
            fail(operation, "Supabase not configured", 0);
            return null;
        }

        if (!validIdentifier(table)) {
            fail(operation, "Invalid table name", 0);
            return null;
        }

        String endpoint =
                supabaseURL + "/rest/v1/" + table;

        if (!query.isEmpty()) {
            endpoint += "?" + query;
        }

        HttpURLConnection connection = null;

        try {
            URL url = new URL(endpoint);

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod(method);
            connection.setConnectTimeout(timeout);
            connection.setReadTimeout(timeout);

            connection.setRequestProperty(
                    "apikey", apiKey);

            connection.setRequestProperty(
                    "Authorization", "Bearer " + apiKey);

            connection.setRequestProperty(
                    "Content-Type", "application/json");

            connection.setRequestProperty(
                    "Accept", "application/json");

            if ("PATCH".equals(method)) {
                connection.setRequestProperty(
                        "Prefer", "return=representation");
            }

            if ("POST".equals(method)) {
                connection.setRequestProperty(
                        "Prefer", "return=representation");
            }

            if (body != null) {
                connection.setDoOutput(true);

                try (OutputStream os =
                             connection.getOutputStream()) {

                    os.write(body.getBytes("UTF-8"));
                    os.flush();
                }
            }

            int status = connection.getResponseCode();

            InputStream stream =
                    status >= 200 && status < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            String response = readStream(stream);

            if (status >= 200 && status < 300) {

                success(operation, response);

                return response;

            } else {

                fail(operation, response, status);

                return null;
            }

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // -------------------------------
    // HELPERS
    // -------------------------------

    private String readStream(InputStream input)
            throws Exception {

        if (input == null) return "";

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        byte[] buffer = new byte[4096];

        int count;

        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }

        return output.toString("UTF-8");
    }

    private String encode(String value)
            throws Exception {

        return URLEncoder.encode(value, "UTF-8");
    }

    private boolean validIdentifier(String value) {
        return value != null &&
                value.matches("[a-zA-Z_][a-zA-Z0-9_]*");
    }

    private Object parseValue(String value)
            throws Exception {

        try {
            return new JSONTokener(value).nextValue();
        } catch (Exception e) {
            return value;
        }
    }

    private void success(
            String operation,
            String response) {

        handler.post(() ->
                OperationSuccess(operation, response));
    }

    private void fail(
            String operation,
            String message,
            int status) {

        handler.post(() ->
                ErrorOccurred(
                        operation,
                        message == null ? "" : message,
                        status
                ));
    }

    // -------------------------------
    // EVENTS
    // -------------------------------

    @SimpleEvent(description = "Data received successfully")
    public void DataReceived(
            String table,
            String column,
            String json) {

        EventDispatcher.dispatchEvent(
                this,
                "DataReceived",
                table,
                column,
                json
        );
    }

    @SimpleEvent(description = "Operation successful")
    public void OperationSuccess(
            String operation,
            String response) {

        EventDispatcher.dispatchEvent(
                this,
                "OperationSuccess",
                operation,
                response
        );
    }

    @SimpleEvent(description = "Error occurred")
    public void ErrorOccurred(
            String operation,
            String message,
            int statusCode) {

        EventDispatcher.dispatchEvent(
                this,
                "ErrorOccurred",
                operation,
                message,
                statusCode
        );
    }
}
