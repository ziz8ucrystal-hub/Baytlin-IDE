package baytline.io.BackStage.Building.InternalOff;

import android.content.Context;
import android.os.Environment;
import android.util.Log;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * نظام البناء المحلي لـ Baytline IDE (SBDP Style)
 * مرتبط مع:
 * - Home.kt (عرض حالة البناء)
 * - PreView.kt (بناء وتشغيل)
 * - LibStore (استخدام المكتبات المحملة)
 * - Effects (تأثيرات البناء)
 */
public class BuildOff {
    
    private static final String TAG = "BuildOff";
    private static final String BUILD_DIR = "Baytline/Builds";
    private static final String PROJECTS_DIR = "Baytline/Projects";
    private static final String LIBRARIES_DIR = "Baytline/Downloaded_Lib";
    
    // === حالة SBDP ===
    public enum BuildStatus {
        IDLE,           // خامل
        PARSING,        // جاري التحليل
        RESOLVING,      // جاري حل التبعيات
        COMPILING,      // جاري التجميع
        BUNDLING,       // جاري الدمج
        OPTIMIZING,     // جاري التحسين
        PACKAGING,      // جاري التغليف
        SUCCESS,        // نجاح
        ERROR,          // خطأ
        CANCELLED       // ملغي
    }
    
    // === معالج البناء ===
    public static class BuildResult {
        public boolean success;
        public String outputPath;
        public String errorMessage;
        public long buildTime;
        public int fileCount;
        public long outputSize;
        public BuildStatus status;
        
        public BuildResult() {
            this.success = false;
            this.status = BuildStatus.IDLE;
        }
    }
    
    // === معالج الاستدعاء ===
    public interface BuildCallback {
        void onProgress(BuildStatus status, int progress);
        void onSuccess(BuildResult result);
        void onError(String error);
        void onCancelled();
    }
    
    // === المتغيرات الداخلية ===
    private BuildStatus currentStatus = BuildStatus.IDLE;
    private boolean isBuilding = false;
    private Thread buildThread;
    private Context context;
    
    // === بناء SBDP ===
    public BuildOff(Context context) {
        this.context = context;
        ensureDirectories();
    }
    
    // === الدوال الرئيسية ===
    
    /**
     * بناء مشروع من كود مباشر
     */
    public void buildFromCode(String code, String projectName, BuildCallback callback) {
        if (isBuilding) {
            callback.onError("بناء قيد التنفيذ بالفعل");
            return;
        }
        
        isBuilding = true;
        currentStatus = BuildStatus.PARSING;
        
        buildThread = new Thread(() -> {
            BuildResult result = new BuildResult();
            long startTime = System.currentTimeMillis();
            
            try {
                // 1. تحديث الحالة
                updateProgress(callback, BuildStatus.PARSING, 10);
                
                // 2. إنشاء مجلد المشروع
                String projectDir = createProjectDirectory(projectName);
                
                // 3. حفظ ملف الكود الرئيسي
                String mainFile = saveMainCodeFile(projectDir, code, projectName);
                
                // 4. تحديث الحالة
                updateProgress(callback, BuildStatus.RESOLVING, 30);
                
                // 5. تحليل التبعيات
                List<String> dependencies = parseDependencies(code);
                
                // 6. جلب المكتبات المطلوبة
                Map<String, String> libraries = resolveLibraries(dependencies);
                
                // 7. تحديث الحالة
                updateProgress(callback, BuildStatus.COMPILING, 50);
                
                // 8. تجميع الكود مع المكتبات
                String bundledCode = bundleCodeWithLibraries(code, libraries);
                
                // 9. تحديث الحالة
                updateProgress(callback, BuildStatus.OPTIMIZING, 70);
                
                // 10. تحسين الكود
                String optimizedCode = optimizeCode(bundledCode);
                
                // 11. تحديث الحالة
                updateProgress(callback, BuildStatus.PACKAGING, 90);
                
                // 12. إنشاء حزمة البناء
                String outputPath = createBuildPackage(projectDir, optimizedCode, libraries);
                
                // 13. حساب النتائج
                result.success = true;
                result.outputPath = outputPath;
                result.buildTime = System.currentTimeMillis() - startTime;
                result.fileCount = countFiles(outputPath);
                result.outputSize = getFileSize(outputPath);
                result.status = BuildStatus.SUCCESS;
                
                // 14. إرسال النجاح
                callback.onSuccess(result);
                
            } catch (Exception e) {
                Log.e(TAG, "Build error: " + e.getMessage(), e);
                result.success = false;
                result.errorMessage = e.getMessage();
                result.status = BuildStatus.ERROR;
                callback.onError(e.getMessage());
            } finally {
                isBuilding = false;
                currentStatus = BuildStatus.IDLE;
            }
        });
        
        buildThread.start();
    }
    
    /**
     * بناء مشروع محفوظ
     */
    public void buildProject(String projectPath, BuildCallback callback) {
        try {
            // قراءة المشروع المحفوظ
            File projectFile = new File(projectPath);
            if (!projectFile.exists()) {
                callback.onError("المشروع غير موجود: " + projectPath);
                return;
            }
            
            String projectContent = readFile(projectFile);
            String projectName = projectFile.getName().replace(".bproj", "");
            
            // استخدام بناء الكود المباشر
            buildFromCode(projectContent, projectName, callback);
            
        } catch (Exception e) {
            callback.onError("خطأ في قراءة المشروع: " + e.getMessage());
        }
    }
    
    /**
     * بناء المشروع الحالي النشط
     */
    public void buildCurrentProject(BuildCallback callback) {
        String currentProjectPath = getCurrentProjectPath();
        if (currentProjectPath == null || !new File(currentProjectPath).exists()) {
            callback.onError("لا يوجد مشروع نشط");
            return;
        }
        
        buildProject(currentProjectPath, callback);
    }
    
    /**
     * إلغاء البناء الحالي
     */
    public void cancelBuild() {
        if (isBuilding && buildThread != null) {
            buildThread.interrupt();
            isBuilding = false;
            currentStatus = BuildStatus.CANCELLED;
        }
    }
    
    // === دوال المساعدة ===
    
    private void ensureDirectories() {
        String[] directories = {
            BUILD_DIR,
            PROJECTS_DIR,
            LIBRARIES_DIR,
            "Baytline/Cache",
            "Baytline/Logs"
        };
        
        for (String dir : directories) {
            File directory = new File(Environment.getExternalStorageDirectory(), dir);
            if (!directory.exists()) {
                boolean created = directory.mkdirs();
                Log.d(TAG, "Directory " + dir + " created: " + created);
            }
        }
    }
    
    private String createProjectDirectory(String projectName) throws IOException {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String dirName = projectName + "_" + timestamp;
        String projectDir = Environment.getExternalStorageDirectory() + "/" + BUILD_DIR + "/" + dirName;
        
        File dir = new File(projectDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        // إنشاء هيكل المجلدات
        new File(projectDir + "/src").mkdirs();
        new File(projectDir + "/lib").mkdirs();
        new File(projectDir + "/dist").mkdirs();
        new File(projectDir + "/config").mkdirs();
        
        return projectDir;
    }
    
    private String saveMainCodeFile(String projectDir, String code, String projectName) throws IOException {
        String mainFilePath = projectDir + "/src/main.js";
        writeFile(mainFilePath, code);
        
        // حفظ معلومات المشروع
        String projectInfo = "{\n" +
                "  \"name\": \"" + projectName + "\",\n" +
                "  \"type\": \"javascript\",\n" +
                "  \"version\": \"1.0.0\",\n" +
                "  \"main\": \"src/main.js\",\n" +
                "  \"buildDate\": \"" + new Date() + "\"\n" +
                "}";
        
        writeFile(projectDir + "/project.json", projectInfo);
        
        return mainFilePath;
    }
    
    private List<String> parseDependencies(String code) {
        List<String> dependencies = new ArrayList<>();
        
        // البحث عن تعليمات الاستيراد
        String[] lines = code.split("\n");
        for (String line : lines) {
            line = line.trim();
            
            // دعم أنواع مختلفة من الاستيراد
            if (line.startsWith("import") || line.startsWith("require") || line.startsWith("// @include")) {
                // استخراج اسم المكتبة
                String libName = extractLibraryName(line);
                if (libName != null && !libName.isEmpty()) {
                    dependencies.add(libName);
                }
            }
        }
        
        // إضافة المكتبات الأساسية تلقائياً
        if (!dependencies.contains("baytline_core")) {
            dependencies.add("baytline_core");
        }
        
        return dependencies;
    }
    
    private String extractLibraryName(String importLine) {
        // أنماط مختلفة للاستيراد
        String[] patterns = {
            "import.*from.*['\"]([^'\"]+)['\"]",
            "require\\(['\"]([^'\"]+)['\"]\\)",
            "// @include.*['\"]([^'\"]+)['\"]"
        };
        
        for (String pattern : patterns) {
            java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher matcher = regex.matcher(importLine);
            
            if (matcher.find()) {
                String libName = matcher.group(1);
                
                // تنظيف اسم المكتبة
                libName = libName.replace("./", "")
                                 .replace("../", "")
                                 .replace(".js", "")
                                 .replace(".json", "");
                
                return libName;
            }
        }
        
        return null;
    }
    
    private Map<String, String> resolveLibraries(List<String> dependencies) throws IOException {
        Map<String, String> libraries = new HashMap<>();
        
        for (String libName : dependencies) {
            // 1. البحث في المكتبات المحملة
            String localPath = findLocalLibrary(libName);
            if (localPath != null) {
                libraries.put(libName, localPath);
                continue;
            }
            
            // 2. البحث في مكتبات النظام المدمجة
            String embeddedPath = findEmbeddedLibrary(libName);
            if (embeddedPath != null) {
                libraries.put(libName, embeddedPath);
                continue;
            }
            
            // 3. إذا لم توجد، استخدام نسخة بديلة
            String fallbackContent = createFallbackLibrary(libName);
            String fallbackPath = saveFallbackLibrary(libName, fallbackContent);
            libraries.put(libName, fallbackPath);
            
            Log.w(TAG, "Using fallback for library: " + libName);
        }
        
        return libraries;
    }
    
    private String findLocalLibrary(String libName) {
        // البحث في مجلد المكتبات المحملة
        File libDir = new File(Environment.getExternalStorageDirectory(), LIBRARIES_DIR);
        if (!libDir.exists()) {
            return null;
        }
        
        // أنماط أسماء الملفات المحتملة
        String[] possibleNames = {
            libName + ".js",
            libName + ".jar",
            libName + ".zip",
            libName + "/index.js",
            libName + "/main.js"
        };
        
        for (String fileName : possibleNames) {
            File libFile = new File(libDir, fileName);
            if (libFile.exists()) {
                return libFile.getAbsolutePath();
            }
        }
        
        return null;
    }
    
    private String findEmbeddedLibrary(String libName) {
        // مكتبات النظام المدمجة
        Map<String, String> embeddedLibraries = new HashMap<>();
        embeddedLibraries.put("baytline_core", "baytline_core.js");
        embeddedLibraries.put("console", "console.js");
        embeddedLibraries.put("utils", "utils.js");
        embeddedLibraries.put("math", "math.js");
        embeddedLibraries.put("string", "string.js");
        
        String embeddedName = embeddedLibraries.get(libName);
        if (embeddedName != null) {
            // في التطبيق الحقيقي، سيتم قراءة من assets
            return "embedded://" + embeddedName;
        }
        
        return null;
    }
    
    private String createFallbackLibrary(String libName) {
        // إنشاء مكتبة افتراضية بسيطة
        return "// Fallback library for: " + libName + "\n" +
               "// Auto-generated by Baytline IDE\n\n" +
               "module.exports = {\n" +
               "  name: \"" + libName + "\",\n" +
               "  version: \"1.0.0\",\n" +
               "  description: \"Fallback implementation\",\n" +
               "  log: function(message) {\n" +
               "    console.log(\"[\" + this.name + \"] \" + message);\n" +
               "  }\n" +
               "};";
    }
    
    private String saveFallbackLibrary(String libName, String content) throws IOException {
        String fallbackDir = Environment.getExternalStorageDirectory() + "/" + BUILD_DIR + "/fallback_libs";
        File dir = new File(fallbackDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String filePath = fallbackDir + "/" + libName + ".js";
        writeFile(filePath, content);
        
        return filePath;
    }
    
    private String bundleCodeWithLibraries(String code, Map<String, String> libraries) throws IOException {
        StringBuilder bundle = new StringBuilder();
        
        // 1. إضافة رأس الحزمة
        bundle.append("// === Baytline IDE Bundle ===\n");
        bundle.append("// Generated: ").append(new Date()).append("\n");
        bundle.append("// Libraries: ").append(libraries.size()).append("\n\n");
        
        // 2. إضافة المكتبات
        for (Map.Entry<String, String> entry : libraries.entrySet()) {
            String libName = entry.getKey();
            String libPath = entry.getValue();
            
            bundle.append("// Library: ").append(libName).append("\n");
            
            if (libPath.startsWith("embedded://")) {
                // مكتبة مدمجة
                String embeddedContent = getEmbeddedLibraryContent(libPath.replace("embedded://", ""));
                bundle.append(embeddedContent).append("\n\n");
            } else {
                // مكتبة من ملف
                String libContent = readFile(new File(libPath));
                bundle.append(libContent).append("\n\n");
            }
        }
        
        // 3. إضافة الكود الرئيسي
        bundle.append("// === Main Code ===\n");
        bundle.append("(function() {\n");
        bundle.append("  try {\n");
        bundle.append(code).append("\n");
        bundle.append("  } catch (error) {\n");
        bundle.append("    console.error(\"Runtime error:\", error);\n");
        bundle.append("  }\n");
        bundle.append("})();\n");
        
        return bundle.toString();
    }
    
    private String optimizeCode(String code) {
        // تحسينات بسيطة للكود
        String optimized = code;
        
        // 1. إزالة المسافات الزائدة
        optimized = optimized.replaceAll("\\s+", " ");
        
        // 2. إزالة التعليقات (اختياري)
        // optimized = optimized.replaceAll("//.*", "");
        // optimized = optimized.replaceAll("/\\*.*?\\*/", "");
        
        // 3. تقصير أسماء المتغيرات الشائعة
        optimized = optimized.replace("function ", "function ");
        optimized = optimized.replace("console.log", "log");
        
        return optimized;
    }
    
    private String createBuildPackage(String projectDir, String code, Map<String, String> libraries) throws IOException {
        // 1. حفظ الكود المحسن
        String optimizedPath = projectDir + "/dist/bundle.js";
        writeFile(optimizedPath, code);
        
        // 2. إنشاء ملف HTML للمعاينة
        String htmlContent = createHtmlPreview(code);
        String htmlPath = projectDir + "/dist/preview.html";
        writeFile(htmlPath, htmlContent);
        
        // 3. إنشاء ملف المعلومات
        String infoContent = createBuildInfo(projectDir, libraries);
        String infoPath = projectDir + "/dist/build_info.json";
        writeFile(infoPath, infoContent);
        
        // 4. إنشاء حزمة ZIP
        String zipPath = projectDir + "/dist/build_" + System.currentTimeMillis() + ".zip";
        createZipFile(projectDir + "/dist", zipPath);
        
        return zipPath;
    }
    
    private String createHtmlPreview(String code) {
        return "<!DOCTYPE html>\n" +
               "<html>\n" +
               "<head>\n" +
               "    <meta charset=\"UTF-8\">\n" +
               "    <title>Baytline Preview</title>\n" +
               "    <style>\n" +
               "        body { margin: 0; padding: 20px; background: #1e1e1e; color: #fff; }\n" +
               "        #output { background: #2d2d2d; padding: 15px; border-radius: 8px; margin-top: 20px; }\n" +
               "        .log { color: #4CAF50; }\n" +
               "        .error { color: #F44336; }\n" +
               "        .warn { color: #FF9800; }\n" +
               "    </style>\n" +
               "</head>\n" +
               "<body>\n" +
               "    <h1>👁️ معاينة Baytline</h1>\n" +
               "    <div id=\"output\"></div>\n" +
               "    <script>\n" +
               "        // Override console methods\n" +
               "        const originalLog = console.log;\n" +
               "        const originalError = console.error;\n" +
               "        const originalWarn = console.warn;\n" +
               "        \n" +
               "        console.log = function(...args) {\n" +
               "            originalLog.apply(console, args);\n" +
               "            displayLog('log', args);\n" +
               "        };\n" +
               "        \n" +
               "        console.error = function(...args) {\n" +
               "            originalError.apply(console, args);\n" +
               "            displayLog('error', args);\n" +
               "        };\n" +
               "        \n" +
               "        console.warn = function(...args) {\n" +
               "            originalWarn.apply(console, args);\n" +
               "            displayLog('warn', args);\n" +
               "        };\n" +
               "        \n" +
               "        function displayLog(type, args) {\n" +
               "            const output = document.getElementById('output');\n" +
               "            const div = document.createElement('div');\n" +
               "            div.className = type;\n" +
               "            div.textContent = args.join(' ');\n" +
               "            output.appendChild(div);\n" +
               "        }\n" +
               "        \n" +
               "        // User code\n" +
               code + "\n" +
               "    </script>\n" +
               "</body>\n" +
               "</html>";
    }
    
    private String createBuildInfo(String projectDir, Map<String, String> libraries) {
        JSONObject info = new JSONObject();
        try {
            info.put("buildDate", new Date().toString());
            info.put("buildType", "offline");
            info.put("projectPath", projectDir);
            info.put("librariesCount", libraries.size());
            
            JSONArray libsArray = new JSONArray();
            for (String libName : libraries.keySet()) {
                libsArray.put(libName);
            }
            info.put("libraries", libsArray);
            
            // معلومات النظام
            info.put("systemTime", System.currentTimeMillis());
            info.put("freeMemory", Runtime.getRuntime().freeMemory());
            info.put("totalMemory", Runtime.getRuntime().totalMemory());
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating build info", e);
        }
        
        return info.toString();
    }
    
    private void createZipFile(String sourceDir, String zipPath) throws IOException {
        FileOutputStream fos = new FileOutputStream(zipPath);
        ZipOutputStream zos = new ZipOutputStream(fos);
        
        File sourceFile = new File(sourceDir);
        addDirectoryToZip(sourceFile, sourceFile.getName(), zos);
        
        zos.close();
        fos.close();
    }
    
    private void addDirectoryToZip(File directory, String basePath, ZipOutputStream zos) throws IOException {
        File[] files = directory.listFiles();
        if (files == null) return;
        
        for (File file : files) {
            if (file.isDirectory()) {
                addDirectoryToZip(file, basePath + "/" + file.getName(), zos);
            } else {
                byte[] buffer = new byte[1024];
                FileInputStream fis = new FileInputStream(file);
                zos.putNextEntry(new ZipEntry(basePath + "/" + file.getName()));
                
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, length);
                }
                
                zos.closeEntry();
                fis.close();
            }
        }
    }
    
    // === دوال SBDP للربط مع FrontStage ===
    
    /**
     * التحقق من وجود مشروع حالي
     */
    public boolean hasCurrentProject(Context context) {
        String currentPath = getCurrentProjectPath();
        if (currentPath == null) return false;
        
        File projectFile = new File(currentPath);
        return projectFile.exists() && projectFile.length() > 0;
    }
    
    /**
     * الحصول على مسار المشروع الحالي
     */
    public String getCurrentProjectPath() {
        File currentFile = new File(Environment.getExternalStorageDirectory(), "Baytline/current_project.bayt");
        if (currentFile.exists()) {
            return currentFile.getAbsolutePath();
        }
        return null;
    }
    
    /**
     * الحصول على حالة البناء الحالية
     */
    public BuildStatus getCurrentStatus() {
        return currentStatus;
    }
    
    /**
     * التحقق إذا كان النظام يعمل
     */
    public boolean isAvailable(Context context) {
        // التحقق من وجود مساحة تخزين
        File storage = Environment.getExternalStorageDirectory();
        long freeSpace = storage.getFreeSpace();
        
        // يحتاج على الأقل 50MB مساحة حرة
        return freeSpace > 50 * 1024 * 1024;
    }
    
    /**
     * التحقق إذا كان البناء جارياً
     */
    public boolean isBuilding() {
        return isBuilding;
    }
    
    /**
     * الحصول على آخر خطأ
     */
    public String getLastError() {
        // يمكن حفظ الأخطاء في ملف log
        File logFile = new File(Environment.getExternalStorageDirectory(), "Baytline/Logs/build_errors.log");
        if (logFile.exists()) {
            try {
                return readFile(logFile);
            } catch (IOException e) {
                return "Error reading log: " + e.getMessage();
            }
        }
        return "No errors logged";
    }
    
    /**
     * الحصول على إحصائيات البناء
     */
    public Map<String, Object> getBuildStats() {
        Map<String, Object> stats = new HashMap<>();
        
        File buildDir = new File(Environment.getExternalStorageDirectory(), BUILD_DIR);
        if (buildDir.exists()) {
            File[] builds = buildDir.listFiles();
            stats.put("totalBuilds", builds != null ? builds.length : 0);
        }
        
        stats.put("currentStatus", currentStatus.name());
        stats.put("isBuilding", isBuilding);
        stats.put("lastBuildTime", System.currentTimeMillis());
        
        return stats;
    }
    
    // === دوال مساعدة للقراءة/الكتابة ===
    
    private String readFile(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        BufferedReader reader = new BufferedReader(new FileReader(file));
        String line;
        
        while ((line = reader.readLine()) != null) {
            content.append(line).append("\n");
        }
        
        reader.close();
        return content.toString();
    }
    
    private void writeFile(String path, String content) throws IOException {
        FileWriter writer = new FileWriter(path);
        writer.write(content);
        writer.close();
    }
    
    private String getEmbeddedLibraryContent(String libName) {
        // في التطبيق الحقيقي، سيتم قراءة من assets
        Map<String, String> embeddedLibs = new HashMap<>();
        embeddedLibs.put("baytline_core.js", 
            "// Baytline Core Library\n" +
            "var Baytline = {\n" +
            "    version: '1.0.0',\n" +
            "    log: function(msg) { console.log('[Baytline] ' + msg); },\n" +
            "    error: function(msg) { console.error('[Baytline] ' + msg); },\n" +
            "    warn: function(msg) { console.warn('[Baytline] ' + msg); }\n" +
            "};\n" +
            "module.exports = Baytline;");
        
        embeddedLibs.put("console.js",
            "// Console utilities\n" +
            "module.exports = {\n" +
            "    log: console.log,\n" +
            "    error: console.error,\n" +
            "    warn: console.warn,\n" +
            "    info: console.info\n" +
            "};");
        
        return embeddedLibs.getOrDefault(libName, "// Library not found: " + libName);
    }
    
    private void updateProgress(BuildCallback callback, BuildStatus status, int progress) {
        currentStatus = status;
        if (callback != null) {
            callback.onProgress(status, progress);
        }
    }
    
    private int countFiles(String path) {
        File file = new File(path);
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            return files != null ? files.length : 0;
        }
        return 1;
    }
    
    private long getFileSize(String path) {
        File file = new File(path);
        return file.length();
    }
    
    // === فئة JSON مبسطة ===
    private static class JSONObject {
        private StringBuilder sb = new StringBuilder();
        private boolean first = true;
        
        public JSONObject() {
            sb.append("{");
        }
        
        public JSONObject put(String key, Object value) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            
            sb.append("\"").append(key).append("\":");
            
            if (value instanceof String) {
                sb.append("\"").append(value).append("\"");
            } else if (value instanceof Number) {
                sb.append(value);
            } else if (value instanceof Boolean) {
                sb.append(value);
            } else if (value instanceof JSONArray) {
                sb.append(value.toString());
            } else if (value instanceof JSONObject) {
                sb.append(value.toString());
            } else {
                sb.append("\"").append(value.toString()).append("\"");
            }
            
            return this;
        }
        
        @Override
        public String toString() {
            return sb.toString() + "}";
        }
    }
    
    private static class JSONArray {
        private StringBuilder sb = new StringBuilder();
        private boolean first = true;
        
        public JSONArray() {
            sb.append("[");
        }
        
        public JSONArray put(Object value) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            
            if (value instanceof String) {
                sb.append("\"").append(value).append("\"");
            } else {
                sb.append(value);
            }
            
            return this;
        }
        
        @Override
        public String toString() {
            return sb.toString() + "]";
        }
    }
}