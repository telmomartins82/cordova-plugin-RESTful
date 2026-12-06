package cordova.plugin.restful;

import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CallbackContext;
import org.apache.cordova.PluginResult;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.loopj.android.http.AsyncHttpClient;
import com.loopj.android.http.AsyncHttpResponseHandler;
import com.loopj.android.http.JsonHttpResponseHandler;

import cz.msebera.android.httpclient.Header;
import cz.msebera.android.httpclient.entity.ByteArrayEntity;
import cz.msebera.android.httpclient.message.BasicHeader;
import cz.msebera.android.httpclient.protocol.HTTP;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * RESTful requests for Cordova.
 *
 * Every request ends in exactly one call to success or error: network failures
 * (no network, host not reachable, timeout), empty responses and unexpected
 * response formats all go to error/success instead of crashing the app.
 */
public class RESTful extends CordovaPlugin {

    /** Timeout used when none is given, in milliseconds. */
    private static final int DEFAULT_TIMEOUT = 10000;

    private static final String AUTHORIZATION = "Authorization";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        if (action.equals("get")) {
            String user = optString(args, 0);
            String pass = optString(args, 1);
            String url = optString(args, 2);
            String authorization = optString(args, 3);
            JSONObject headers = args.optJSONObject(4);
            int timeout = args.optInt(5, 0);
            this.get(user, pass, url, authorization, headers, timeout, callbackContext);
            return true;
        } else if (action.equals("getSimple")) {
            String url = optString(args, 0);
            this.get(url, callbackContext);
            return true;
        } else if (action.equals("post")) {
            String user = optString(args, 0);
            String pass = optString(args, 1);
            String url  = optString(args, 2);
            String body = args.isNull(3) ? "" : args.getString(3);
            int timeout = args.optInt(4, 0);
            String contentType = optString(args, 5); // null when not passed or empty
            String authorization = optString(args, 6);
            JSONObject headers = args.optJSONObject(7);
            this.post(user, pass, url, body, timeout, contentType, authorization, headers, callbackContext);
            return true;
        } else if (action.equals("checkAdmin")) {
            String user = optString(args, 0);
            String pass = optString(args, 1);
            String url  = optString(args, 2);
            this.checkAdmin(user, pass, url, callbackContext);
            return true;
        } else if (action.equals("isReachable")) {
            String url = optString(args, 0);
            this.isReachable(url, callbackContext);
            return true;
        } else if (action.equals("checkService")) {
            String url = optString(args, 0);
            this.get(url, callbackContext);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ helpers

    /** Returns the string at index, or null when it is missing, null or empty. */
    private static String optString(JSONArray args, int index) {
        if (args.isNull(index)) {
            return null;
        }
        String value = args.optString(index, null);
        return (value == null || value.length() == 0) ? null : value;
    }

    /**
     * A new client for each request, so that the timeout and the credentials of
     * one request never leak into another one.
     * Basic auth with user/pass, unless an explicit Authorization is given
     * (it is then sent as a header, see buildHeaders) or user/pass are empty.
     */
    private static AsyncHttpClient newClient(int timeout, String user, String pass, String authorization) {
        AsyncHttpClient client = new AsyncHttpClient();
        // Connect and response timeouts (the library uses 10 seconds for values under 1000).
        client.setTimeout(timeout > 0 ? timeout : DEFAULT_TIMEOUT);
        // No automatic retries (the library retries up to 5 times by default): a failure goes
        // straight to the error callback, the timeout is close to the maximum wait, and a POST
        // is never sent twice.
        client.setMaxRetriesAndTimeout(0, 0);
        if (authorization == null && (user != null || pass != null)) {
            client.setBasicAuth(user != null ? user : "", pass != null ? pass : "");
        }
        return client;
    }

    /**
     * Builds the request headers from a JS object { "Header-Name": "value", ... }.
     * If authorization is given, it is sent as the Authorization header (it wins over
     * one in the headers object). If skipContentType is true, Content-Type is left
     * out (on POST it is passed separately, with the body).
     */
    private static Header[] buildHeaders(JSONObject headers, String authorization, boolean skipContentType) {
        List<Header> list = new ArrayList<Header>();
        if (headers != null) {
            Iterator<String> keys = headers.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                if (skipContentType && HTTP.CONTENT_TYPE.equalsIgnoreCase(name)) {
                    continue;
                }
                if (authorization != null && AUTHORIZATION.equalsIgnoreCase(name)) {
                    continue;
                }
                list.add(new BasicHeader(name, headers.optString(name, "")));
            }
        }
        if (authorization != null) {
            list.add(new BasicHeader(AUTHORIZATION, authorization));
        }
        return list.isEmpty() ? null : list.toArray(new Header[list.size()]);
    }

    /** Returns the Content-Type given in the headers, or the default value. */
    private static String contentTypeFrom(JSONObject headers, String defaultValue) {
        if (headers != null) {
            Iterator<String> keys = headers.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                if (HTTP.CONTENT_TYPE.equalsIgnoreCase(name)) {
                    String value = headers.optString(name, "");
                    return value.length() > 0 ? value : defaultValue;
                }
            }
        }
        return defaultValue;
    }

    private static String bytesToString(byte[] bytes) {
        return bytes == null ? "" : new String(bytes, UTF8);
    }

    /** Error message used when there is no response body to return. */
    private static String errorMessage(String method, int statusCode, String url, Throwable throwable) {
        return "onFailure, " + method + " " +
                "Status Code: " + statusCode + ", " +
                "URL: " + url + ", " +
                "Error message: " + (throwable != null ? throwable.getMessage() : "unknown") +
                " ";
    }

    /**
     * Sends the error callback: the response body if there is one
     * (JSONObject, JSONArray or non-empty String), else the fallback message.
     */
    private static void sendError(CallbackContext callbackContext, Object body, String fallbackMessage) {
        try {
            if (body instanceof JSONObject) {
                callbackContext.error((JSONObject) body);
            } else if (body instanceof JSONArray) {
                callbackContext.sendPluginResult(new PluginResult(PluginResult.Status.ERROR, (JSONArray) body));
            } else if (body instanceof String && ((String) body).length() > 0) {
                callbackContext.error((String) body);
            } else {
                callbackContext.error(fallbackMessage);
            }
        } catch (Throwable t) {
            callbackContext.error(fallbackMessage);
        }
    }

    /** Last resort: an unexpected exception while handling a response. */
    private static void sendUnexpected(CallbackContext callbackContext, String method, String url, Throwable t) {
        callbackContext.error("onFailure, " + method + " URL: " + url + ", Unexpected error: " + t);
    }

    /**
     * Response handler for requests whose result is returned as text
     * (post, getSimple, checkService, checkAdmin).
     */
    private static AsyncHttpResponseHandler textHandler(final String method, final String url, final CallbackContext callbackContext) {
        return new AsyncHttpResponseHandler() {
            @Override
            public void onSuccess(int statusCode, Header[] headers, byte[] response) {
                try {
                    callbackContext.success(bytesToString(response));
                } catch (Throwable t) {
                    sendUnexpected(callbackContext, method, url, t);
                }
            }

            @Override
            public void onFailure(int statusCode, Header[] headers, byte[] errorResponse, Throwable e) {
                // statusCode 0 = no response (no network, host not reachable, timeout)
                try {
                    callbackContext.error(errorMessage(method, statusCode, url, e));
                } catch (Throwable t) {
                    sendUnexpected(callbackContext, method, url, t);
                }
            }
        };
    }

    // ----------------------------------------------------------------- requests

    private void get(String user, String pass, final String url, String authorization, JSONObject headers, int timeout, final CallbackContext callbackContext) {
        if (url == null) {
            callbackContext.error("Get, needs 3 arguments : user: String, pass: String, url: String.");
            return;
        }
        try {
            AsyncHttpClient client = newClient(timeout, user, pass, authorization);
            // useRFC5179CompatibilityMode = false: a text (non JSON) response goes to
            // onSuccess(String) instead of onFailure.
            client.get(this.cordova.getActivity().getApplicationContext(), url, buildHeaders(headers, authorization, false), null, new JsonHttpResponseHandler(false) {

                // Success: the JSON response (object or array), or the text when it is not JSON.

                @Override
                public void onSuccess(int statusCode, Header[] headers, JSONObject response) {
                    try {
                        if (response != null) {
                            callbackContext.success(response);
                        } else {
                            callbackContext.success(""); // empty response, e.g. 204
                        }
                    } catch (Throwable t) {
                        sendUnexpected(callbackContext, "GET", url, t);
                    }
                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, JSONArray response) {
                    try {
                        if (response != null) {
                            callbackContext.success(response);
                        } else {
                            callbackContext.success("");
                        }
                    } catch (Throwable t) {
                        sendUnexpected(callbackContext, "GET", url, t);
                    }
                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, String responseString) {
                    try {
                        callbackContext.success(responseString != null ? responseString : "");
                    } catch (Throwable t) {
                        sendUnexpected(callbackContext, "GET", url, t);
                    }
                }

                // Failure: the response body when there is one, else an error message.
                // With no response (no network, host not reachable, timeout) the body is null.

                @Override
                public void onFailure(int statusCode, Header[] headers, Throwable throwable, JSONObject errorResponse) {
                    sendError(callbackContext, errorResponse, errorMessage("GET", statusCode, url, throwable));
                }

                @Override
                public void onFailure(int statusCode, Header[] headers, Throwable throwable, JSONArray errorResponse) {
                    sendError(callbackContext, errorResponse, errorMessage("GET", statusCode, url, throwable));
                }

                @Override
                public void onFailure(int statusCode, Header[] headers, String responseString, Throwable throwable) {
                    sendError(callbackContext, responseString, errorMessage("GET", statusCode, url, throwable));
                }
            });
        } catch (Throwable t) {
            sendUnexpected(callbackContext, "GET", url, t);
        }
    }// get

    private void post(String user, String pass, final String url, String body, int timeout, String contentType, String authorization, JSONObject headers, final CallbackContext callbackContext) {
        if (url == null) {
            callbackContext.error("Post, needs 4 arguments : user: String, pass: String, url: String, body: String.");
            return;
        }
        try {
            AsyncHttpClient client = newClient(timeout, user, pass, authorization);

            // The body comes from JS as text and is sent exactly as received.
            ByteArrayEntity entity = new ByteArrayEntity((body != null ? body : "").getBytes(UTF8));

            // Content-Type of the body: contentType input > Content-Type in headers > none.
            if (contentType == null) {
                contentType = contentTypeFrom(headers, null);
            }
            // With contentType null, neither the entity nor the client add a Content-Type header.
            if (contentType != null) {
                entity.setContentType(new BasicHeader(HTTP.CONTENT_TYPE, contentType));
            }
            client.post(this.cordova.getActivity().getApplicationContext(), url, buildHeaders(headers, authorization, true), entity, contentType,
                    textHandler("POST", url, callbackContext));
        } catch (Throwable t) {
            sendUnexpected(callbackContext, "POST", url, t);
        }
    }// post

    private void checkAdmin(String user, String pass, final String url, final CallbackContext callbackContext) {
        if (url == null) {
            callbackContext.error("CheckAdmin, needs 3 arguments : user: String, pass: String, url: String.");
            return;
        }
        try {
            AsyncHttpClient client = newClient(DEFAULT_TIMEOUT, user, pass, null);
            client.get(url, textHandler("checkAdmin", url, callbackContext));
        } catch (Throwable t) {
            sendUnexpected(callbackContext, "checkAdmin", url, t);
        }
    }// checkAdmin

    private void get(final String url, final CallbackContext callbackContext) {
        if (url == null) {
            callbackContext.error("get simple, needs 1 argument : url: String.");
            return;
        }
        try {
            AsyncHttpClient client = newClient(DEFAULT_TIMEOUT, null, null, null);
            client.get(url, textHandler("GET", url, callbackContext));
        } catch (Throwable t) {
            sendUnexpected(callbackContext, "GET", url, t);
        }
    }// get simple without basic authentication

    private void isReachable(final String targetUrl, final CallbackContext callbackContext) {
        if (targetUrl == null) {
            callbackContext.error("target url must not be null or empty");
            return;
        }
        // Runs in the background, with a timeout, so it never blocks the app.
        cordova.getThreadPool().execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(targetUrl).openConnection();
                    connection.setConnectTimeout(DEFAULT_TIMEOUT);
                    connection.setReadTimeout(DEFAULT_TIMEOUT);
                    connection.setRequestMethod("HEAD");
                    connection.getResponseCode();
                    callbackContext.success("ok : " + targetUrl);
                } catch (Throwable t) {
                    callbackContext.error("Error not reachable");
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        });
    }
}
