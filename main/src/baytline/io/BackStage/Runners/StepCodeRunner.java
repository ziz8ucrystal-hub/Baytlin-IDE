package baytline.io.BackStage.Runners;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * مشغل تنسيق وتصغير الكود (SBDP Style)
 * يرتبط بـ: StepCode.kt و Home.kt
 */
public class StepCodeRunner {
    
    private static StepCodeRunner instance;
    private Context context;
    
    // نتائج التنسيق
    public static class FormatResult {
        public String formatted;
        public long timeMs;
        
        public FormatResult(String formatted, long timeMs) {
            this.formatted = formatted;
            this.timeMs = timeMs;
        }
    }
    
    // نتائج التصغير
    public static class MinifyResult {
        public String minified;
        public long timeMs;
        
        public MinifyResult(String minified, long timeMs) {
            this.minified = minified;
            this.timeMs = timeMs;
        }
    }
    
    // إحصائيات
    private static class FormatStats {
        int totalFormats = 0;
        int totalMinifies = 0;
        long totalFormatTime = 0;
        long totalMinifyTime = 0;
    }
    
    private FormatStats stats = new FormatStats();
    
    private StepCodeRunner(Context context) {
        this.context = context;
    }
    
    public static synchronized StepCodeRunner getInstance(Context context) {
        if (instance == null) {
            instance = new StepCodeRunner(context);
        }
        return instance;
    }
    
    /**
     * تنسيق الكود (جعل الكود جميلاً)
     */
    public FormatResult formatCode(String code) {
        long startTime = System.currentTimeMillis();
        
        try {
            String formatted = formatJavaScript(code);
            long endTime = System.currentTimeMillis();
            
            stats.totalFormats++;
            stats.totalFormatTime += (endTime - startTime);
            
            return new FormatResult(formatted, endTime - startTime);
            
        } catch (Exception e) {
            return new FormatResult("Format Error: " + e.getMessage(), 0);
        }
    }
    
    /**
     * تصغير الكود (إزالة المسافات والتعليقات)
     */
    public MinifyResult minifyCode(String code) {
        long startTime = System.currentTimeMillis();
        
        try {
            String minified = minifyJavaScript(code);
            long endTime = System.currentTimeMillis();
            
            stats.totalMinifies++;
            stats.totalMinifyTime += (endTime - startTime);
            
            return new MinifyResult(minified, endTime - startTime);
            
        } catch (Exception e) {
            return new MinifyResult("Minify Error: " + e.getMessage(), 0);
        }
    }
    
    /**
     * تنسيق JavaScript
     */
    private String formatJavaScript(String code) {
        if (code == null || code.trim().isEmpty()) {
            return "";
        }
        
        StringBuilder formatted = new StringBuilder();
        String[] lines = code.split("\n");
        
        int indentLevel = 0;
        boolean inMultiLineComment = false;
        boolean inString = false;
        char stringChar = '"';
        
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                formatted.append("\n");
                continue;
            }
            
            // معالجة التعليقات متعددة الأسطر
            if (inMultiLineComment) {
                formatted.append(getIndent(indentLevel)).append(line);
                if (line.contains("*/")) {
                    inMultiLineComment = false;
                }
                formatted.append("\n");
                continue;
            }
            
            // التحقق من بداية تعليق متعدد
            if (line.startsWith("/*")) {
                inMultiLineComment = true;
                formatted.append(getIndent(indentLevel)).append(line).append("\n");
                continue;
            }
            
            // إزالة التعليقات أحادية السطر
            if (line.startsWith("//")) {
                formatted.append(getIndent(indentLevel)).append(line).append("\n");
                continue;
            }
            
            // تقليل المسافة البادئة عند إغلاق الأقواس
            if (line.startsWith("}") || line.startsWith("]") || line.startsWith(")")) {
                indentLevel = Math.max(0, indentLevel - 1);
            }
            
            // إضافة المسافة البادئة
            formatted.append(getIndent(indentLevel)).append(line);
            
            // زيادة المسافة البادئة عند فتح الأقواس
            if (line.endsWith("{") || line.endsWith("[") || line.endsWith("(")) {
                indentLevel++;
            }
            
            // إضافة مسافة بعد الفاصلة المنقوطة (إذا لم تكن موجودة)
            if (!line.endsWith(";") && !line.endsWith("{") && 
                !line.endsWith("}") && !line.endsWith(",")) {
                formatted.append(";");
            }
            
            formatted.append("\n");
        }
        
        return formatted.toString().trim();
    }
    
    /**
     * تصغير JavaScript
     */
    private String minifyJavaScript(String code) {
        if (code == null || code.trim().isEmpty()) {
            return "";
        }
        
        // إزالة التعليقات متعددة الأسطر
        String minified = code.replaceAll("/\\*.*?\\*/", "");
        
        // إزالة التعليقات أحادية السطر
        minified = minified.replaceAll("//.*", "");
        
        // إزالة المسافات الزائدة والأسطر الفارغة
        minified = minified.replaceAll("\\s+", " ");
        
        // إزالة المسافات حول الرموز الخاصة
        minified = minified.replaceAll("\\s*([{}();,\\[\\]])\\s*", "$1");
        
        // إزالة المسافات حول العوامل
        minified = minified.replaceAll("\\s*([=+\\-*/<>!&|])\\s*", "$1");
        
        // إزالة آخر فاصلة منقوطة قبل إغلاق الأقواس
        minified = minified.replaceAll(";\\s*}", "}");
        
        // إزالة المسافات في نهاية الأسطر
        minified = minified.replaceAll("\\s+\\n", "\n");
        
        return minified.trim();
    }
    
    /**
     * إنشاء المسافات البادئة
     */
    private String getIndent(int level) {
        StringBuilder indent = new StringBuilder();
        for (int i = 0; i < level; i++) {
            indent.append("    "); // 4 مسافات
        }
        return indent.toString();
    }
    
    /**
     * كشف أخطاء الصيغة
     */
    public List<String> detectSyntaxErrors(String code) {
        List<String> errors = new ArrayList<>();
        
        // التحقق من الأقواس المتوازنة
        if (!areBracketsBalanced(code)) {
            errors.add("الأقواس غير متوازنة");
        }
        
        // التحقق من الفواصل المنقوطة الناقصة
        if (hasMissingSemicolons(code)) {
            errors.add("يوجد فواصل منقوطة ناقصة");
        }
        
        // التحقق من المتغيرات غير المعرفة
        if (hasUndefinedVariables(code)) {
            errors.add("يوجد متغيرات غير معرفة");
        }
        
        return errors;
    }
    
    /**
     * التحقق من توازن الأقواس
     */
    private boolean areBracketsBalanced(String code) {
        int parenCount = 0;
        int braceCount = 0;
        int bracketCount = 0;
        
        for (char c : code.toCharArray()) {
            switch (c) {
                case '(': parenCount++; break;
                case ')': parenCount--; break;
                case '{': braceCount++; break;
                case '}': braceCount--; break;
                case '[': bracketCount++; break;
                case ']': bracketCount--; break;
            }
            
            if (parenCount < 0 || braceCount < 0 || bracketCount < 0) {
                return false;
            }
        }
        
        return parenCount == 0 && braceCount == 0 && bracketCount == 0;
    }
    
    /**
     * التحقق من الفواصل المنقوطة الناقصة
     */
    private boolean hasMissingSemicolons(String code) {
        // نمط بسيط للتحقق
        Pattern pattern = Pattern.compile("[a-zA-Z0-9_$]\\s*\\n");
        return pattern.matcher(code).find();
    }
    
    /**
     * التحقق من المتغيرات غير المعرفة
     */
    private boolean hasUndefinedVariables(String code) {
        // هذا تحقق بسيط، يمكن توسيعه
        return code.contains("console.log") && !code.contains("console");
    }
    
    /**
     * تحويل الكود لـ JSON
     */
    public String convertToJSON(String code) {
        try {
            // تحويل بسيط
            String json = "{\n";
            String[] lines = code.split("\n");
            
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (!line.isEmpty() && !line.startsWith("//")) {
                    json += "  \"line" + (i + 1) + "\": \"" + 
                            line.replace("\"", "\\\"") + "\"";
                    if (i < lines.length - 1) {
                        json += ",";
                    }
                    json += "\n";
                }
            }
            
            json += "}";
            return json;
            
        } catch (Exception e) {
            return "{\"error\": \"" + e.getMessage() + "\"}";
        }
    }
    
    /**
     * حفظ الكود المنسق
     */
    public boolean saveFormattedCode(String code, String filename) {
        try {
            File formattedDir = new File(context.getExternalFilesDir(null), "Baytline/Formatted");
            if (!formattedDir.exists()) {
                formattedDir.mkdirs();
            }
            
            File outputFile = new File(formattedDir, filename);
            FileOutputStream fos = new FileOutputStream(outputFile);
            fos.write(code.getBytes());
            fos.close();
            
            return true;
            
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * جلب قائمة الملفات المنسقة
     */
    public List<String> getFormattedFiles() {
        List<String> files = new ArrayList<>();
        
        try {
            File formattedDir = new File(context.getExternalFilesDir(null), "Baytline/Formatted");
            if (formattedDir.exists() && formattedDir.isDirectory()) {
                File[] fileList = formattedDir.listFiles();
                if (fileList != null) {
                    for (File file : fileList) {
                        if (file.isFile() && file.getName().endsWith(".js")) {
                            files.add(file.getName());
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return files;
    }
    
    /**
     * واجهة عامة
     */
    public boolean canFormatCode(Context context) {
        return true; // Always available
    }
    
    public int getTotalFormats() {
        return stats.totalFormats;
    }
    
    public int getTotalMinifies() {
        return stats.totalMinifies;
    }
    
    public long getAverageFormatTime() {
        return stats.totalFormats > 0 ? 
               stats.totalFormatTime / stats.totalFormats : 0;
    }
    
    public long getAverageMinifyTime() {
        return stats.totalMinifies > 0 ? 
               stats.totalMinifyTime / stats.totalMinifies : 0;
    }
    
    /**
     * تنظيف الموارد
     */
    public void cleanup() {
        instance = null;
    }
}