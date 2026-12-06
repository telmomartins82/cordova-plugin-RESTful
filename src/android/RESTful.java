package cordova.plugin.restful;

import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CallbackContext;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;

import android.content.Context;
import android.util.Log;

import com.loopj.android.http.AsyncHttpClient;
import com.loopj.android.http.AsyncHttpResponseHandler;
import com.loopj.android.http.JsonHttpResponseHandler;
import com.loopj.android.http.RequestParams;

import cz.msebera.android.httpclient.Header;
import cz.msebera.android.httpclient.conn.ConnectTimeoutException;
import cz.msebera.android.httpclient.entity.ByteArrayEntity;
import cz.msebera.android.httpclient.message.BasicHeader;
import cz.msebera.android.httpclient.protocol.HTTP;

import java.io.UnsupportedEncodingException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.URL;
import java.net.UnknownHostException;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * This class echoes a string called from JavaScript.
 */
public class RESTful extends CordovaPlugin {

    AsyncHttpClient client = new AsyncHttpClient();

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        if (action.equals("get")) {
            String user = args.getString(0);
            String pass = args.getString(1);
            String url = args.getString(2);
            String authorization = optString(args, 3);
            JSONObject headers = args.optJSONObject(4);
            this.get(user, pass, url, authorization, headers, callbackContext);
            return true;
        } else if (action.equals("getSimple")) {
            String url = args.getString(0);
            this.get(url, callbackContext);
            return true;
        } else if (action.equals("post")) {
            String user = args.getString(0);
            String pass = args.getString(1);
            String url  = args.getString(2);
            String body = args.isNull(3) ? "" : args.getString(3);
            int timeout = args.getInt(4);
            String contentType = optString(args, 5); // null when not passed or empty
            String authorization = optString(args, 6);
            JSONObject headers = args.optJSONObject(7);
            this.post(user, pass, url, body, timeout, contentType, authorization, headers, callbackContext);
            return true;
        }else if (action.equals("checkAdmin")) {
            String user = args.getString(0);
            String pass = args.getString(1);
            String url  = args.getString(2);
            this.checkAdmin(user, pass, url, callbackContext);
            return true;
        }else if (action.equals("isReachable")) {
            String url = args.getString(0);

            this.isReachable(url, callbackContext);
            return true;
        }else if (action.equals("checkService")) {
            String url = args.getString(0);

            this.get(url, callbackContext);
            return true;
        }
        return false;
    }

    private static final String AUTHORIZATION = "Authorization";

    /** Returns the string at index, or null when it is missing, null or empty. */
    private static String optString(JSONArray args, int index) {
        if (args.isNull(index)) {
            return null;
        }
        String value = args.optString(index, null);
        return (value == null || value.length() == 0) ? null : value;
    }

    /**
     * Builds the request headers from a JS object { "Header-Name": "value", ... }.
     * If authorization is given, it is sent as the Authorization header (it wins over
     * one in the headers object). If skipContentType is true, Content-Type is left
     * out (on POST it is passed separately, with the body).
     */
    private Header[] buildHeaders(JSONObject headers, String authorization, boolean skipContentType) {
        java.util.List<Header> list = new java.util.ArrayList<Header>();
        if (headers != null) {
            java.util.Iterator<String> keys = headers.keys();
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

    /**
     * Basic auth with user/pass, unless an explicit Authorization is given:
     * then the stored credentials are cleared so they don't compete with it
     * (the client is shared between calls).
     */
    private void applyAuth(String user, String pass, String authorization) {
        if (authorization != null) {
            client.clearCredentialsProvider();
        } else {
            client.setBasicAuth(user, pass);
        }
    }

    /** Returns the Content-Type given in the headers, or the default value. */
    private String contentTypeFrom(JSONObject headers, String defaultValue) {
        if (headers != null) {
            java.util.Iterator<String> keys = headers.keys();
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

    private void get(String user, String pass, String url, String authorization, JSONObject headers, final CallbackContext callbackContext) {
        if (user != null && user.length() > 0 || pass != null && pass.length() > 0 || url != null && url.length() > 0) {

            applyAuth(user, pass, authorization);
            client.get(this.cordova.getActivity().getApplicationContext(), url, buildHeaders(headers, authorization, false), null, new JsonHttpResponseHandler() {

                @Override
                public void onStart() {
                    // called before request is started

                }

                @Override
                public void onFailure(int statusCode, Header[] headers, Throwable throwable, JSONObject errorResponse) {
                    // called when response HTTP status is "4XX" (eg. 401, 403, 404)
                    // String errorMsg = "GET, onFailure\n"+
                    // "\nstatusCode: "+Integer.toString(statusCode)+
                    // "\nJSONObject.errorResponse: "+errorResponse.toString()+
                    // "";

                    //String errorMsg = "onFailure, GET " +
                    //    "Status Code: " + Integer.toString(statusCode) + ", " +
                    //    "Error message: " + throwable.getMessage() +
                    //    " ";

                    callbackContext.error(errorResponse);
                }

                public void onFailure(int statusCode, Header[] headers, String responseString, Throwable throwable) {

                    //String errorMsg = "onFailure, GET " +
                    //    "Status Code: " + Integer.toString(statusCode) + ", " +
                    //    "Error message: " + throwable.getMessage() +
                    //    " ";

                    callbackContext.error(responseString);
                }

                @Override
                public void onRetry(int retryNo) {
                    // called when request is retried

                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, JSONObject response) {
                    // If the response is JSONObject instead of expected JSONArray

                    try {

                        callbackContext.success(response);

                    } catch (Exception e) {
                        e.printStackTrace();
                        callbackContext.error("catch error onSuccess (JSONObject)");
                    }

                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, JSONArray timeline) {
                    // Pull out the first event on the public timeline

                    try {

                        callbackContext.success(timeline);
                        System.out.println(timeline.toString());

                    } catch (Exception e) {
                        callbackContext.error("catch error onSuccess (JSONObject)");
                        e.printStackTrace();
                    }
                }

            });

        } else {
           callbackContext.error("Get, needs 3 arguments : user: String, pass: String, url: String.");
        }
    }// get

    private void post(String user, String pass, String url, String body, int timeout, String contentType, String authorization, JSONObject headers, final CallbackContext callbackContext) {

        if (user != null && user.length() > 0 || pass != null && pass.length() > 0 || url != null && url.length() > 0 || body != null && body.length() > 0) {

            applyAuth(user, pass, authorization);
            client.setTimeout(timeout);
            final String urlMsg = url;

            // The body comes from JS as text and is sent exactly as received
            // (it used to be parsed as a JSONArray, which failed for any other body).
            ByteArrayEntity entity;
            try {
                entity = new ByteArrayEntity((body != null ? body : "").getBytes("UTF-8"));
            } catch (UnsupportedEncodingException e) {
                callbackContext.error("Post, could not encode body as UTF-8: " + e.getMessage());
                return;
            }

            // Content-Type of the body: contentType input > Content-Type in headers > none.
            if (contentType == null) {
                contentType = contentTypeFrom(headers, null);
            }
            // With contentType null, neither the entity nor the client add a Content-Type header.
            if (contentType != null) {
                entity.setContentType(new BasicHeader(HTTP.CONTENT_TYPE, contentType));
            }
            client.post(this.cordova.getActivity().getApplicationContext(), url, buildHeaders(headers, authorization, true), entity, contentType, new AsyncHttpResponseHandler() {

                @Override
                public void onStart() {
                    // called before request is started
                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, byte[] response) {
                    // called when response HTTP status is "200 OK"
                    String resp = new String(response);
                    callbackContext.success(resp);
                }

                @Override
                public void onFailure(int statusCode, Header[] headers, byte[] errorResponse, Throwable e) {
                    // called when response HTTP status is "4XX" (eg. 401, 403, 404)
                    // String errorMsg = "Post, onFailure\n"+
                    // "\nstatusCode: "+Integer.toString(statusCode)+
                    // "\nerrorResponse: "+new String(errorResponse)+
                    // "";

                    String errorMsg = "onFailure, POST " +
                        "Status Code: " + Integer.toString(statusCode) + ", " +
                        "Error message: " + e.getMessage() + ", " +
                        "URL: " + urlMsg +
                        " ";
                    
                    callbackContext.error(errorMsg);
                }

                @Override
                public void onRetry(int retryNo) {
                    // called when request is retried
                }
            });

        } else {
            callbackContext.error("Post, needs 4 arguments : user: String, pass: String, url: String, body: String.");
        }
    }// post

     private void checkAdmin(String user, String pass, String url, final CallbackContext callbackContext) {
        if (user != null && user.length() > 0 || pass != null && pass.length() > 0 || url != null && url.length() > 0) {

            client.setBasicAuth(user, pass);
            //client.setConnectTimeout(2000);

            client.get(url, new AsyncHttpResponseHandler() {

                @Override
                public void onStart() {
                    // called before request is started
                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, byte[] response) {
                    // called when response HTTP status is "200 OK"
                    String resp = new String(response);
                    callbackContext.success(resp);
                }

                @Override
                public void onFailure(int statusCode, Header[] headers, byte[] errorResponse, Throwable e) {
                    // called when response HTTP status is "4XX" (eg. 401, 403, 404)
                    // String errorMsg = "checkAdmin, onFailure\n" +
                    //         "\nstatusCode: " + Integer.toString(statusCode) +
                    //         "\nJSONObject.errorResponse: " + new String(errorResponse) +
                    //         "";
                    String errorMsg = "onFailure checkAdmin, " +
                            "Status Code: " + Integer.toString(statusCode) + ", " +
                            "Error message: " + e.getMessage() +
                            " ";
    
                    callbackContext.error(errorMsg);
                }

                @Override
                public void onRetry(int retryNo) {
                    // called when request is retried
                }
            });


        } else {
            callbackContext.error("CheckAdmin, needs 3 arguments : user: String, pass: String, url: String.");
        }
    }// checkAdmin


    private void get(String url, final CallbackContext callbackContext) {
        final String urlFinal = url;
        if (url != null && url.length() > 0) {

            client.get(url, new AsyncHttpResponseHandler() {

                @Override
                public void onStart() {
                    // called before request is started
                }

                @Override
                public void onSuccess(int statusCode, Header[] headers, byte[] response) {
                    // called when response HTTP status is "200 OK"
                    String resp = new String(response);
                    callbackContext.success(resp);
                }

                @Override
                public void onFailure(int statusCode, Header[] headers, byte[] errorResponse, Throwable e) {
                    // called when response HTTP status is "4XX" (eg. 401, 403, 404)

                    // printStackTrace to String
                    // StringWriter sw = new StringWriter();
                    // PrintWriter pw = new PrintWriter(sw);
                    // e.printStackTrace(pw);
                    // String = printStackTraceString = sw.toString();

                    String errorMsg = "onFailure, " +
                            "Status Code: " + Integer.toString(statusCode) + ", " +
                            "URL: " + urlFinal + ", " +
                            "Error message: " + e.getMessage() +
                            " ";
    
                    callbackContext.error(errorMsg);
                }

                @Override
                public void onRetry(int retryNo) {
                    // called when request is retried
                }
            });


        } else {
            callbackContext.error("get simple, needs 1 argument : url: String.");
        }
    }// get simple without basic authentication


    public boolean isReachable(String targetUrl, final CallbackContext callbackContext)
    {
        
        if (targetUrl != null && targetUrl.length() > 0) {
        try
        {
        	HttpURLConnection httpUrlConnection = (HttpURLConnection) new URL(
                    targetUrl).openConnection();
            httpUrlConnection.setRequestMethod("HEAD");
            int responseCode = httpUrlConnection.getResponseCode();
            System.out.println("ok");
            callbackContext.success("ok : "+targetUrl);
            return responseCode == HttpURLConnection.HTTP_OK;

        } catch (UnknownHostException noInternetConnection)
        {

        	noInternetConnection.printStackTrace();
            callbackContext.error("Error not reachable");
            return false;
        }
        catch (Exception e)
        {	
        	e.printStackTrace();
            callbackContext.error("Error not reachable");
            return false;
        }
        }else{
            callbackContext.error("target url must not be null or empty");
            return false;
        }
    }

}
