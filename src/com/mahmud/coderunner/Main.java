package com.mahmud.coderunner;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.io.*;
import java.net.*;

public class Main extends Activity {
    EditText codeInput;
    Spinner languageSpinner;
    Button runBtn;
    TextView outputTerminal;
    Handler mainHandler = new Handler(Looper.getMainLooper());
    String SERVER_URL = "http://YOUR_SERVER_IP:8000/execute";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        codeInput = findViewById(R.id.code_input);
        languageSpinner = findViewById(R.id.language_spinner);
        runBtn = findViewById(R.id.run_btn);
        outputTerminal = findViewById(R.id.output_terminal);
        String[] langs = {"python", "node", "c", "cpp", "java", "bash"};
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, langs);
        languageSpinner.setAdapter(ad);
        runBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String code = codeInput.getText().toString();
                final String lang = languageSpinner.getSelectedItem().toString();
                outputTerminal.setText("جارٍ التنفيذ...\n");
                new Thread(new Runnable() {
                    public void run() {
                        final String res = exec(code, lang);
                        mainHandler.post(new Runnable() {
                            public void run() { outputTerminal.setText(res); }
                        });
                    }
                }).start();
            }
        });
    }

    String exec(String code, String lang) {
        try {
            URL u = new URL(SERVER_URL);
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setConnectTimeout(10000);
            c.setReadTimeout(60000);
            String json = "{\"code\":\"" + code.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\",\"language\":\"" + lang + "\"}";
            OutputStream os = c.getOutputStream();
            os.write(json.getBytes("UTF-8"));
            os.flush();
            os.close();
            int rc = c.getResponseCode();
            InputStream is = (rc == 200) ? c.getInputStream() : c.getErrorStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append("\n");
            r.close();
            if (rc == 200) {
                String t = sb.toString();
                int i = t.indexOf("\"output\":\"");
                if (i >= 0) {
                    int s = i + 10;
                    int e = t.indexOf("\"}", s);
                    if (e > 0) return t.substring(s, e).replace("\\n", "\n");
                }
                return t;
            }
            return "خطأ السيرفر: " + rc + " " + sb.toString();
        } catch (Exception e) {
            return "فشل: " + e.getMessage();
        }
    }
}