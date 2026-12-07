package com.mahmud.coderunner;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class Main extends Activity {
    private EditText codeInput;
    private Spinner languageSpinner;
    private Button runBtn;
    private TextView outputTerminal;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final String SERVER_URL = "http://YOUR_SERVER_IP:8000/execute";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        codeInput = (EditText) findViewById(R.id.code_input);
        languageSpinner = (Spinner) findViewById(R.id.language_spinner);
        runBtn = (Button) findViewById(R.id.run_btn);
        outputTerminal = (TextView) findViewById(R.id.output_terminal);

        String[] languages = {"python", "node", "c", "cpp", "java", "bash"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, languages);
        languageSpinner.setAdapter(adapter);

        runBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String code = codeInput.getText().toString();
                final String lang = languageSpinner.getSelectedItem().toString();
                outputTerminal.setText("جارٍ التنفيذ...\n");
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final String result = sendCode(code, lang);
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                outputTerminal.setText(result);
                            }
                        });
                    }
                }).start();
            }
        });
    }

    private String sendCode(String code, String lang) {
        try {
            URL url = new URL(SERVER_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(60000);

            String escaped = code.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
            String json = "{\"code\":\"" + escaped + "\",\"language\":\"" + lang + "\"}";

            OutputStream os = conn.getOutputStream();
            os.write(json.getBytes("UTF-8"));
            os.flush();
            os.close();

            int responseCode = conn.getResponseCode();
            java.io.InputStream is = (responseCode == 200) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();

            if (responseCode == 200) {
                String text = sb.toString();
                int idx = text.indexOf("\"output\":\"");
                if (idx != -1) {
                    int start = idx + 10;
                    int end = text.indexOf("\"}", start);
                    if (end != -1) {
                        return text.substring(start, end).replace("\\n", "\n").replace("\\\"", "\"");
                    }
                }
                return text;
            } else {
                return "خطأ في السيرفر (" + responseCode + "): " + sb.toString();
            }
        } catch (Exception e) {
            return "فشل الاتصال بالسيرفر: " + e.getMessage();
        }
    }
}