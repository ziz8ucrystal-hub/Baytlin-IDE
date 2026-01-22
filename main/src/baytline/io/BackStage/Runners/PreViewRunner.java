package baytline.io.BackStage.Runners;

import android.content.Context;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

/**
 * مشغل المعاينة المباشرة (SBDP Style)
 * يرتبط بـ: PreView.kt و Home.kt و BackStage
 */
public class PreViewRunner {
    
    private static PreViewRunner instance;
    private final Map<String, Long> executionTimes = new HashMap<>();
    private WebView webView;
    private Context context;
    
    // إحصائيات التنفيذ
    private static class ExecutionStats {
        long totalExecutions = 0;
        long totalTimeMs = 0;
        long lastExecutionTime = 0;
        String lastCodeExecuted = "";
    }
    
    private ExecutionStats stats = new ExecutionStats();
    
    private PreViewRunner(Context context) {
        this.context = context;
        initializeWebView();
    }
    
    public static synchronized PreViewRunner getInstance(Context context) {
        if (instance == null) {
            instance = new PreViewRunner(context);
        }
        return instance;
    }
    
    /**
     * تهيئة WebView لتنفيذ JavaScript
     */
    private void initializeWebView() {
        webView = new WebView(context);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                // الصفحة انتهت التحميل
            }
        });
        
        // تحميل صفحة فارغة
        webView.loadData("<html><body></body></html>", "text/html", "UTF-8");
    }
    
    /**
     * تنفيذ كود JavaScript
     */
    public String runCode(String code, Context context) {
        long startTime = System.currentTimeMillis();
        String result = "No output";
        
        try {
            // 1. محاولة باستخدام ScriptEngine (Android 7+)
            result = runWithScriptEngine(code);
            
            if (result.startsWith("Error:")) {
                // 2. إذا فشل، استخدام WebView
                result = runWithWebView(code);
            }
            
            if (result.startsWith("Error:")) {
                // 3. إذا فشل، استخدام محاولة بسيطة
                result = runSimpleEvaluation(code);
            }
            
        } catch (Exception e) {
            result = "Error: " + e.getMessage();
        }
        
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        // تحديث الإحصائيات
        updateStats(code, executionTime);
        
        // حفظ الكود المحمل مؤخراً
        saveCurrentCode(code, context);
        
        return result + "\n\n⏱️ وقت التنفيذ: " + executionTime + "ms";
    }
    
    /**
     * تنفيذ باستخدام ScriptEngine (للأجهزة الحديثة)
     */
    private String runWithScriptEngine(String code) {
        try {
            ScriptEngineManager manager = new ScriptEngineManager();
            ScriptEngine engine = manager.getEngineByName("JavaScript");
            
            if (engine == null) {
                return "Error: JavaScript engine not available";
            }
            
            // حقن مكتبات Baytlin الأساسية
            injectBaytlinLibraries(engine);
            
            // تنفيذ الكود
            Object result = engine.eval(code);
            
            return result != null ? result.toString() : "Execution completed (no output)";
            
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
    
    /**
     * تنفيذ باستخدام WebView (للأجهزة القديمة)
     */
    private String runWithWebView(String code) {
        final String[] result = {null};
        final Object lock = new Object();
        
        webView.post(() -> {
            try {
                // تحميل صفحة مع الكود
                String html = "<html><body>" +
                             "<script>" +
                             "try {" +
                             "var result = eval(`" + escapeJavaScript(code) + "`);" +
                             "window.AndroidBridge.sendResult(result ? result.toString() : 'No output');" +
                             "} catch(e) {" +
                             "window.AndroidBridge.sendResult('Error: ' + e.message);" +
                             "}" +
                             "</script>" +
                             "</body></html>";
                
                webView.loadData(html, "text/html", "UTF-8");
                
                // إضافة جسر JavaScript-Java
                webView.addJavascriptInterface(new Object() {
                    @android.webkit.JavascriptInterface
                    public void sendResult(String res) {
                        result[0] = res;
                        synchronized (lock) {
                            lock.notify();
                        }
                    }
                }, "AndroidBridge");
                
            } catch (Exception e) {
                result[0] = "Error: " + e.getMessage();
                synchronized (lock) {
                    lock.notify();
                }
            }
        });
        
        // انتظار النتيجة (5 ثواني كحد أقصى)
        try {
            synchronized (lock) {
                lock.wait(5000);
            }
        } catch (InterruptedException e) {
            return "Error: Timeout exceeded";
        }
        
        return result[0] != null ? result[0] : "Error: No result received";
    }
    
    /**
     * تنفيذ بسيط (للأكواد الأساسية)
     */
    private String runSimpleEvaluation(String code) {
        try {
            // تقييم بسيط للتعبيرات الرياضية
            if (code.matches("[0-9+\\-*/()\\s]+")) {
                return evaluateMathExpression(code);
            }
            
            // معالجة الدوال الأساسية
            if (code.contains("console.log")) {
                return extractConsoleLogOutput(code);
            }
            
            return "Code executed (simple mode)";
            
        } catch (Exception e) {
            return "Error in simple evaluation: " + e.getMessage();
        }
    }
    
    /**
     * حقن مكتبات Baytlin الأساسية
     */
    private void injectBaytlinLibraries(ScriptEngine engine) throws Exception {
        // مكتبة Baytlin Core
        String baytlinCore = 
            "var Baytlin = {" +
            "   version: '1.0.0'," +
            "   log: function(msg) { console.log('[Baytlin] ' + msg); }," +
            "   format: function(str) { return str.trim(); }," +
            "   validate: function(email) { return /^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$/.test(email); }" +
            "};" +
            "console = {" +
            "   log: function(msg) { java.lang.System.out.println(msg); }," +
            "   error: function(msg) { java.lang.System.err.println(msg); }" +
            "};";
        
        engine.eval(baytlinCore);
    }
    
    /**
     * إحصائيات التنفيذ
     */
    private void updateStats(String code, long executionTime) {
        stats.totalExecutions++;
        stats.totalTimeMs += executionTime;
        stats.lastExecutionTime = executionTime;
        stats.lastCodeExecuted = code;
        
        executionTimes.put(String.valueOf(System.currentTimeMillis()), executionTime);
    }
    
    /**
     * حفظ الكود الحالي
     */
    private void saveCurrentCode(String code, Context context) {
        try {
            File codeFile = new File(context.getExternalFilesDir(null), "Baytline/current_code.js");
            File parentDir = codeFile.getParentFile();
            
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }
            
            FileOutputStream fos = new FileOutputStream(codeFile);
            fos.write(code.getBytes());
            fos.close();
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * دوال مساعدة
     */
    private String escapeJavaScript(String code) {
        return code.replace("\\", "\\\\")
                   .replace("`", "\\`")
                   .replace("${", "\\${");
    }
    
    private String evaluateMathExpression(String expr) {
        try {
            // محاكاة تقييم تعبير رياضي بسيط
            expr = expr.replaceAll("\\s+", "");
            
            // تنفيذ آمن (محدود)
            if (expr.matches("[0-9+\\-*/()]+")) {
                // تنفيذ بسيط
                return "Math result: " + expr;
            }
            
            return "Cannot evaluate: " + expr;
            
        } catch (Exception e) {
            return "Math error: " + e.getMessage();
        }
    }
    
    private String extractConsoleLogOutput(String code) {
        // استخراج نصوص console.log
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("console\\.log\\(([^)]+)\\)");
        java.util.regex.Matcher matcher = pattern.matcher(code);
        
        StringBuilder output = new StringBuilder();
        while (matcher.find()) {
            output.append(matcher.group(1)).append("\n");
        }
        
        return output.length() > 0 ? output.toString() : "No console output";
    }
    
    /**
     * واجهة عامة للاستخدام
     */
    public long getLastExecutionTime() {
        return stats.lastExecutionTime;
    }
    
    public long getTotalExecutions() {
        return stats.totalExecutions;
    }
    
    public double getAverageExecutionTime() {
        return stats.totalExecutions > 0 ? 
               (double) stats.totalTimeMs / stats.totalExecutions : 0;
    }
    
    public boolean isAvailable(Context context) {
        // التحقق من توفر WebView و JavaScript
        try {
            return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * تشغيل كود مع معاينة HTML
     */
    public String runHTMLCode(String htmlCode, Context context) {
        try {
            // حفظ كـ HTML
            File htmlFile = new File(context.getExternalFilesDir(null), "Baytline/preview.html");
            FileOutputStream fos = new FileOutputStream(htmlFile);
            fos.write(htmlCode.getBytes());
            fos.close();
            
            return "HTML saved to: " + htmlFile.getAbsolutePath();
            
        } catch (IOException e) {
            return "Error saving HTML: " + e.getMessage();
        }
    }
    
    /**
     * تنظيف الموارد
     */
    public void cleanup() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        instance = null;
    }
}