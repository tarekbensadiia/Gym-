// ==================== ملف: util/SupabaseConnection.java (محدث للنسخة المعدلة) ====================
package util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

public class SupabaseConnection {
    // معلومات الاتصال
    private static final String SUPABASE_URL = "https://kbtxuiuxlkmqfrzybbma.supabase.co";
    // Supabase Service Role Key must be provided via environment variable to avoid committing secrets.
    private static final String SUPABASE_SERVICE_KEY = System.getenv("SUPABASE_SERVICE_ROLE_KEY");
    
    /**
     * تنفيذ استعلام GET على جدول معين
     */
    public static JSONArray executeQuery(String table, String select) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table + "?select=" + select;
        System.out.println("Executing query: " + urlString);
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        
        int responseCode = conn.getResponseCode();
        System.out.println("Response code: " + responseCode);
        
        if (responseCode == 200) {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            
            if (response.length() == 0 || response.toString().equals("[]")) {
                return new JSONArray();
            }
            return new JSONArray(response.toString());
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            throw new Exception("Error " + responseCode + ": " + response.toString());
        }
    }
    
    /**
     * تنفيذ استعلام GET مع شرط
     */
    public static JSONArray executeQueryWithFilter(String table, String select, String filter) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table + "?select=" + select + "&" + filter;
        System.out.println("Executing query with filter: " + urlString);
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        
        int responseCode = conn.getResponseCode();
        System.out.println("Response code: " + responseCode);
        
        if (responseCode == 200) {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            
            if (response.length() == 0 || response.toString().equals("[]")) {
                return new JSONArray();
            }
            return new JSONArray(response.toString());
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            throw new Exception("Error " + responseCode + ": " + response.toString());
        }
    }
    
    /**
     * إدراج بيانات في جدول
     */
    public static JSONObject insertIntoTable(String table, JSONObject data) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table;
        System.out.println("Inserting into table: " + urlString);
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Prefer", "return=representation");
        conn.setDoOutput(true);
        
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = data.toString().getBytes("utf-8");
            os.write(input, 0, input.length);
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("Response code: " + responseCode);
        
        if (responseCode == 201) {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            
            JSONArray results = new JSONArray(response.toString());
            return results.getJSONObject(0);
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            throw new Exception("Error " + responseCode + ": " + response.toString());
        }
    }
    
    /**
     * تحديث بيانات في جدول
     */
    public static int updateTable(String table, JSONObject data, String filter) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table + "?" + filter;
        System.out.println("Updating table: " + urlString);
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("PATCH");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Prefer", "return=minimal");
        conn.setDoOutput(true);
        
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = data.toString().getBytes("utf-8");
            os.write(input, 0, input.length);
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("Response code: " + responseCode);
        
        if (responseCode == 204) {
            return 1;
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            throw new Exception("Error " + responseCode + ": " + response.toString());
        }
    }
    
    /**
     * حذف بيانات من جدول
     */
    public static int deleteFromTable(String table, String filter) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/" + table + "?" + filter;
        System.out.println("Deleting from table: " + urlString);
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("DELETE");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        
        int responseCode = conn.getResponseCode();
        System.out.println("Response code: " + responseCode);
        
        if (responseCode == 204) {
            return 1;
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            throw new Exception("Error " + responseCode + ": " + response.toString());
        }
    }
    
    /**
     * استدعاء دالة RPC في Supabase
     */
    public static JSONObject callRPC(String functionName, JSONObject params) throws Exception {
        String urlString = SUPABASE_URL + "/rest/v1/rpc/" + functionName;
        System.out.println("Calling RPC: " + functionName + " with params: " + params.toString());
        
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("apikey", SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_SERVICE_KEY);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = params.toString().getBytes("utf-8");
            os.write(input, 0, input.length);
            os.flush();
        }
        
        int responseCode = conn.getResponseCode();
        System.out.println("RPC response code: " + responseCode);
        
        if (responseCode == 200 || responseCode == 201) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"))) {
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
                String responseStr = response.toString();
                System.out.println("RPC response: " + responseStr);
                
                if (responseStr != null && !responseStr.isEmpty()) {
                    return new JSONObject(responseStr);
                } else {
                    JSONObject emptyResult = new JSONObject();
                    emptyResult.put("success", true);
                    return emptyResult;
                }
            }
        } else {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"))) {
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
                System.err.println("RPC error response: " + response.toString());
                
                JSONObject errorResult = new JSONObject();
                errorResult.put("success", false);
                errorResult.put("error", response.toString());
                errorResult.put("code", responseCode);
                
                try {
                    if (response.length() > 0) {
                        JSONObject errorJson = new JSONObject(response.toString());
                        errorResult.put("message", errorJson.optString("message", "Unknown error"));
                    }
                } catch (Exception e) {
                    errorResult.put("message", response.toString());
                }
                
                return errorResult;
            }
        }
    }
}