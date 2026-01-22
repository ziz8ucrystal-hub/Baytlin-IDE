package baytline.io.BackStage.Libraries.LibStore;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Environment;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * نظام متجر المكتبات المتكامل (SBDP Style)
 * يدعم مكتبات Frontend و Backend الشهيرة
 * مرتبط بـ FrontStage و Dynamic One Server
 */
public class LibStoreSystem {
    
    // === ثوابت النظام ===
    private static final String TAG = "LibStoreSystem";
    private static final String LIBRARY_DIR = "Baytline/Downloaded_Lib";
    private static final String CACHE_DIR = "Baytline/Cache";
    private static final String CONFIG_FILE = "library_config.json";
    
    // === Dynamic One Server ===
    private static final String DYNAMIC_ONE_SERVER = "https://dynamic-one.baytline.com";
    private static final String PACKAGES_API = DYNAMIC_ONE_SERVER + "/api/v1/packages";
    private static final String DOWNLOAD_API = DYNAMIC_ONE_SERVER + "/api/v1/download";
    
    // === مكتبات افتراضية للبداية ===
    private static final Map<String, Library> VIRTUAL_LIBRARIES = new HashMap<String, Library>() {{
        // === مكتبات Frontend ===
        
        // JavaScript Frameworks
        put("react", new Library(
            "React",
            "react",
            "18.2.0",
            "مكتبة React لبناء واجهات المستخدم",
            "120KB",
            "https://unpkg.com/react@18.2.0/umd/react.production.min.js",
            "Frontend",
            Arrays.asList("facebook")
        ));
        
        put("vue", new Library(
            "Vue.js",
            "vue",
            "3.3.4",
            "إطار عمل Vue.js التقدمي",
            "95KB",
            "https://unpkg.com/vue@3.3.4/dist/vue.global.prod.js",
            "Frontend",
            Arrays.asList("evanyou")
        ));
        
        put("angular", new Library(
            "Angular",
            "angular",
            "16.1.0",
            "إطار عمل Angular الكامل",
            "550KB",
            "https://cdn.jsdelivr.net/npm/@angular/core@16.1.0/bundles/core.umd.min.js",
            "Frontend",
            Arrays.asList("google")
        ));
        
        // CSS Frameworks
        put("bootstrap", new Library(
            "Bootstrap",
            "bootstrap",
            "5.3.0",
            "إطار عمل CSS الأكثر شعبية",
            "200KB",
            "https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js",
            "Frontend",
            Arrays.asList("twitter")
        ));
        
        put("tailwind", new Library(
            "Tailwind CSS",
            "tailwind",
            "3.3.3",
            "إطار CSS utility-first",
            "2.5MB",
            "https://cdn.tailwindcss.com",
            "Frontend",
            Arrays.asList("tailwindlabs")
        ));
        
        put("material-ui", new Library(
            "Material-UI",
            "material-ui",
            "5.14.0",
            "مكونات React مبنية على Material Design",
            "450KB",
            "https://unpkg.com/@mui/material@5.14.0/umd/material-ui.production.min.js",
            "Frontend",
            Arrays.asList("mui")
        ));
        
        // JavaScript Utilities
        put("jquery", new Library(
            "jQuery",
            "jquery",
            "3.7.0",
            "مكتبة JavaScript سريعة وصغيرة",
            "90KB",
            "https://code.jquery.com/jquery-3.7.0.min.js",
            "Frontend",
            Arrays.asList("jquery")
        ));
        
        put("lodash", new Library(
            "Lodash",
            "lodash",
            "4.17.21",
            "مكتبة أدوات JavaScript حديثة",
            "70KB",
            "https://cdn.jsdelivr.net/npm/lodash@4.17.21/lodash.min.js",
            "Frontend",
            Arrays.asList("lodash")
        ));
        
        put("axios", new Library(
            "Axios",
            "axios",
            "1.4.0",
            "عميل HTTP مبني على الوعود",
            "15KB",
            "https://cdn.jsdelivr.net/npm/axios@1.4.0/dist/axios.min.js",
            "Frontend",
            Arrays.asList("axios")
        ));
        
        // === مكتبات Backend ===
        
        // Node.js Libraries
        put("express", new Library(
            "Express.js",
            "express",
            "4.18.2",
            "إطار ويب سريع وغير متحيز لـ Node.js",
            "210KB",
            "https://registry.npmjs.org/express/-/express-4.18.2.tgz",
            "Backend",
            Arrays.asList("expressjs")
        ));
        
        put("mongoose", new Library(
            "Mongoose",
            "mongoose",
            "7.4.0",
            "ODM لـ MongoDB و Node.js",
            "180KB",
            "https://registry.npmjs.org/mongoose/-/mongoose-7.4.0.tgz",
            "Backend",
            Arrays.asList("mongoosejs")
        ));
        
        put("socket.io", new Library(
            "Socket.IO",
            "socket.io",
            "4.6.1",
            "مكتبة للاتصال في الوقت الحقيقي",
            "95KB",
            "https://cdn.socket.io/4.6.1/socket.io.min.js",
            "Backend",
            Arrays.asList("socketio")
        ));
        
        // Python Libraries
        put("flask", new Library(
            "Flask",
            "flask",
            "2.3.2",
            "إطار ويب Python خفيف الوزن",
            "1.2MB",
            "https://files.pythonhosted.org/packages/flask-2.3.2.tar.gz",
            "Backend",
            Arrays.asList("pallets")
        ));
        
        put("django", new Library(
            "Django",
            "django",
            "4.2.3",
            "إطار ويب Python عالي المستوى",
            "8.5MB",
            "https://files.pythonhosted.org/packages/Django-4.2.3.tar.gz",
            "Backend",
            Arrays.asList("django")
        ));
        
        put("requests", new Library(
            "Requests",
            "requests",
            "2.31.0",
            "مكتبة HTTP لأنسانية Python",
            "420KB",
            "https://files.pythonhosted.org/packages/requests-2.31.0.tar.gz",
            "Backend",
            Arrays.asList("psf")
        ));
        
        // === Mobile Development ===
        
        put("flutter", new Library(
            "Flutter SDK",
            "flutter",
            "3.22.0",
            "إطار تطبيقات الموبايل من Google",
            "1.2GB",
            "https://storage.googleapis.com/flutter_infra_release/releases/stable/windows/flutter_windows_3.22.0-stable.zip",
            "Mobile",
            Arrays.asList("google", "flutter")
        ));
        
        put("react-native", new Library(
            "React Native",
            "react-native",
            "0.72.3",
            "إطار لتطبيقات الموبايل الأصلية",
            "850MB",
            "https://registry.npmjs.org/react-native/-/react-native-0.72.3.tgz",
            "Mobile",
            Arrays.asList("facebook")
        ));
        
        // === Databases ===
        
        put("mongodb", new Library(
            "MongoDB Driver",
            "mongodb",
            "5.7.0",
            "برنامج تشغيل MongoDB لـ Node.js",
            "320KB",
            "https://registry.npmjs.org/mongodb/-/mongodb-5.7.0.tgz",
            "Database",
            Arrays.asList("mongodb")
        ));
        
        put("mysql", new Library(
            "MySQL",
            "mysql",
            "2.18.1",
            "عميل MySQL لـ Node.js",
            "280KB",
            "https://registry.npmjs.org/mysql/-/mysql-2.18.1.tgz",
            "Database",
            Arrays.asList("mysql")
        ));
        
        // === مكتبات Baytline الخاصة ===
        
        put("baytline-core", new Library(
            "Baytline Core",
            "baytline-core",
            "1.0.0",
            "المكتبة الأساسية لـ Baytline IDE",
            "45KB",
            "https://raw.githubusercontent.com/baytline/core/main/baytline-core.js",
            "Baytline",
            Arrays.asList("baytline")
        ));
        
        put("baytline-utils", new Library(
            "Baytline Utils",
            "baytline-utils",
            "1.0.0",
            "أدوات مساعدة لـ Baytline IDE",
            "25KB",
            "https://raw.githubusercontent.com/baytline/utils/main/baytline-utils.js",
            "Baytline",
            Arrays.asList("baytline")
        ));
    }};
    
    // === متغيرات المثيل ===
    private Context context;
    private Map<String, Library> downloadedLibraries;
    private Map<String, DownloadTask> activeDownloads;
    
    // === واجهات SBDP ===
    public interface DownloadCallback {
        void onProgress(String libraryId, int percentage, long downloadedBytes, long totalBytes);
        void onSuccess(String libraryId, String filePath);
        void onError(String libraryId, String errorMessage);
    }
    
    public interface LibraryListCallback {
        void onLibrariesLoaded(List<Library> libraries);
        void onError(String errorMessage);
    }
    
    // === البناء ===
    
    public LibStoreSystem() {
        this.downloadedLibraries = new ConcurrentHashMap<>();
        this.activeDownloads = new ConcurrentHashMap<>();
        loadDownloadedLibraries();
    }
    
    public LibStoreSystem(Context context) {
        this.context = context;
        this.downloadedLibraries = new ConcurrentHashMap<>();
        this.activeDownloads = new ConcurrentHashMap<>();
        loadDownloadedLibraries();
    }
    
    // === الوظائف الأساسية ===
    
    /**
     * الحصول على جميع المكتبات المتاحة
     */
    public List<Library> getAvailableLibraries() {
        List<Library> libraries = new ArrayList<>();
        
        // 1. المكتبات الافتراضية
        libraries.addAll(VIRTUAL_LIBRARIES.values());
        
        // 2. المكتبات المحملة (تحديث حالتها)
        for (Library lib : libraries) {
            lib.setDownloaded(isLibraryDownloaded(lib.getId()));
            lib.setDownloadPath(getLibraryPath(lib.getId()));
            lib.setLocalSize(getLibrarySize(lib.getId()));
        }
        
        // 3. ترتيب حسب الشعبية والنوع
        Collections.sort(libraries, new Comparator<Library>() {
            @Override
            public int compare(Library l1, Library l2) {
                // المكتبات المحملة أولاً
                if (l1.isDownloaded() && !l2.isDownloaded()) return -1;
                if (!l1.isDownloaded() && l2.isDownloaded()) return 1;
                
                // ثم مكتبات Baytline
                if (l1.getCategory().equals("Baytline") && !l2.getCategory().equals("Baytline")) return -1;
                if (!l1.getCategory().equals("Baytline") && l2.getCategory().equals("Baytline")) return 1;
                
                // ثم حسب النوع
                return l1.getCategory().compareTo(l2.getCategory());
            }
        });
        
        return libraries;
    }
    
    /**
     * الحصول على مكتبات حسب الفئة
     */
    public List<Library> getLibrariesByCategory(String category) {
        List<Library> filtered = new ArrayList<>();
        for (Library lib : getAvailableLibraries()) {
            if (lib.getCategory().equalsIgnoreCase(category)) {
                filtered.add(lib);
            }
        }
        return filtered;
    }
    
    /**
     * البحث في المكتبات
     */
    public List<Library> searchLibraries(String query) {
        List<Library> results = new ArrayList<>();
        String searchQuery = query.toLowerCase();
        
        for (Library lib : getAvailableLibraries()) {
            if (lib.getName().toLowerCase().contains(searchQuery) ||
                lib.getDescription().toLowerCase().contains(searchQuery) ||
                lib.getCategory().toLowerCase().contains(searchQuery) ||
                lib.getAuthor().toLowerCase().contains(searchQuery)) {
                results.add(lib);
            }
        }
        
        return results;
    }
    
    /**
     * الحصول على المكتبات الشعبية
     */
    public List<Library> getPopularLibraries(int limit) {
        List<Library> allLibraries = getAvailableLibraries();
        List<Library> popular = new ArrayList<>();
        
        // مكتبات Frontend شعبية
        String[] popularIds = {"react", "vue", "bootstrap", "jquery", "axios"};
        
        for (String id : popularIds) {
            Library lib = VIRTUAL_LIBRARIES.get(id);
            if (lib != null) {
                lib.setDownloaded(isLibraryDownloaded(id));
                popular.add(lib);
            }
        }
        
        // إذا لم تكن كافية، أضف المزيد
        if (popular.size() < limit) {
            int needed = limit - popular.size();
            for (Library lib : allLibraries) {
                if (!popular.contains(lib) && popular.size() < limit) {
                    popular.add(lib);
                }
            }
        }
        
        return popular.subList(0, Math.min(limit, popular.size()));
    }
    
    // === إدارة التحميل ===
    
    /**
     * تحميل مكتبة
     */
    public void downloadLibrary(String libraryId, DownloadCallback callback) {
        if (activeDownloads.containsKey(libraryId)) {
            callback.onError(libraryId, "التحميل جاري بالفعل");
            return;
        }
        
        Library library = VIRTUAL_LIBRARIES.get(libraryId);
        if (library == null) {
            callback.onError(libraryId, "المكتبة غير موجودة");
            return;
        }
        
        if (isLibraryDownloaded(libraryId)) {
            callback.onSuccess(libraryId, getLibraryPath(libraryId));
            return;
        }
        
        DownloadTask task = new DownloadTask(library, callback);
        activeDownloads.put(libraryId, task);
        new Thread(task).start();
    }
    
    /**
     * إلغاء تحميل
     */
    public void cancelDownload(String libraryId) {
        DownloadTask task = activeDownloads.get(libraryId);
        if (task != null) {
            task.cancel();
            activeDownloads.remove(libraryId);
        }
    }
    
    /**
     * الحصول على حالة التحميل
     */
    public DownloadStatus getDownloadStatus(String libraryId) {
        DownloadTask task = activeDownloads.get(libraryId);
        if (task != null) {
            return task.getStatus();
        }
        
        if (isLibraryDownloaded(libraryId)) {
            return new DownloadStatus(100, 0, 0, true, false);
        }
        
        return new DownloadStatus(0, 0, 0, false, false);
    }
    
    // === إدارة المكتبات المحملة ===
    
    /**
     * التحقق إذا المكتبة محملة
     */
    public boolean isLibraryDownloaded(String libraryId) {
        File libraryDir = getLibraryDirectory(libraryId);
        return libraryDir.exists() && libraryDir.listFiles() != null && libraryDir.listFiles().length > 0;
    }
    
    /**
     * الحصول على المكتبات المحملة
     */
    public List<Library> getDownloadedLibraries() {
        List<Library> downloaded = new ArrayList<>();
        
        for (Library lib : VIRTUAL_LIBRARIES.values()) {
            if (isLibraryDownloaded(lib.getId())) {
                lib.setDownloaded(true);
                lib.setDownloadPath(getLibraryPath(lib.getId()));
                lib.setLocalSize(getLibrarySize(lib.getId()));
                downloaded.add(lib);
            }
        }
        
        return downloaded;
    }
    
    /**
     * حذف مكتبة محملة
     */
    public boolean deleteLibrary(String libraryId) {
        File libraryDir = getLibraryDirectory(libraryId);
        if (libraryDir.exists()) {
            return deleteDirectory(libraryDir);
        }
        return false;
    }
    
    /**
     * الحصول على مسار المكتبة
     */
    public String getLibraryPath(String libraryId) {
        File libraryDir = getLibraryDirectory(libraryId);
        if (libraryDir.exists()) {
            File[] files = libraryDir.listFiles();
            if (files != null && files.length > 0) {
                return files[0].getAbsolutePath();
            }
        }
        return null;
    }
    
    /**
     * الحصول على حجم المكتبة المحلية
     */
    public String getLibrarySize(String libraryId) {
        File libraryDir = getLibraryDirectory(libraryId);
        if (libraryDir.exists()) {
            long size = getFolderSize(libraryDir);
            return formatFileSize(size);
        }
        return "0 B";
    }
    
    // === اتصال الشبكة ===
    
    /**
     * التحقق من اتصال الإنترنت
     */
    public boolean hasInternetConnection(Context context) {
        if (context == null) return true; // للتجربة بدون Context
        
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
        }
        return false;
    }
    
    /**
     * الحصول على سرعة الاتصال المقدرة
     */
    public String getConnectionSpeed() {
        // يمكن تطوير هذا لاحقاً
        return "سرعة عادية";
    }
    
    // === دوال مساعدة ===
    
    private File getLibraryDirectory(String libraryId) {
        File baseDir = new File(Environment.getExternalStorageDirectory(), LIBRARY_DIR);
        File libraryDir = new File(baseDir, libraryId);
        if (!libraryDir.exists()) {
            libraryDir.mkdirs();
        }
        return libraryDir;
    }
    
    private File getCacheDirectory() {
        File cacheDir = new File(Environment.getExternalStorageDirectory(), CACHE_DIR);
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        return cacheDir;
    }
    
    private void loadDownloadedLibraries() {
        File baseDir = new File(Environment.getExternalStorageDirectory(), LIBRARY_DIR);
        if (baseDir.exists() && baseDir.isDirectory()) {
            File[] libraryDirs = baseDir.listFiles();
            if (libraryDirs != null) {
                for (File dir : libraryDirs) {
                    if (dir.isDirectory() && VIRTUAL_LIBRARIES.containsKey(dir.getName())) {
                        downloadedLibraries.put(dir.getName(), VIRTUAL_LIBRARIES.get(dir.getName()));
                    }
                }
            }
        }
    }
    
    private long getFolderSize(File directory) {
        long length = 0;
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    length += file.length();
                } else {
                    length += getFolderSize(file);
                }
            }
        }
        return length;
    }
    
    private String formatFileSize(long size) {
        if (size <= 0) return "0 B";
        
        final String[] units = new String[] {"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        
        return new DecimalFormat("#,##0.#").format(size / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }
    
    private boolean deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
        }
        return directory.delete();
    }
    
    // === فئات البيانات ===
    
    public static class Library {
        private String name;
        private String id;
        private String version;
        private String description;
        private String size;
        private String downloadUrl;
        private String category;
        private List<String> authors;
        private boolean downloaded;
        private String downloadPath;
        private String localSize;
        
        public Library(String name, String id, String version, String description, 
                      String size, String downloadUrl, String category, List<String> authors) {
            this.name = name;
            this.id = id;
            this.version = version;
            this.description = description;
            this.size = size;
            this.downloadUrl = downloadUrl;
            this.category = category;
            this.authors = authors;
            this.downloaded = false;
        }
        
        // Getters and Setters
        public String getName() { return name; }
        public String getId() { return id; }
        public String getVersion() { return version; }
        public String getDescription() { return description; }
        public String getSize() { return size; }
        public String getDownloadUrl() { return downloadUrl; }
        public String getCategory() { return category; }
        public String getAuthor() { 
            return authors != null && !authors.isEmpty() ? authors.get(0) : "Unknown"; 
        }
        public List<String> getAuthors() { return authors; }
        public boolean isDownloaded() { return downloaded; }
        public void setDownloaded(boolean downloaded) { this.downloaded = downloaded; }
        public String getDownloadPath() { return downloadPath; }
        public void setDownloadPath(String downloadPath) { this.downloadPath = downloadPath; }
        public String getLocalSize() { return localSize != null ? localSize : size; }
        public void setLocalSize(String localSize) { this.localSize = localSize; }
    }
    
    public static class DownloadStatus {
        private int progress;
        private long downloadedBytes;
        private long totalBytes;
        private boolean isDownloading;
        private boolean isCompleted;
        
        public DownloadStatus(int progress, long downloadedBytes, long totalBytes, 
                             boolean isDownloading, boolean isCompleted) {
            this.progress = progress;
            this.downloadedBytes = downloadedBytes;
            this.totalBytes = totalBytes;
            this.isDownloading = isDownloading;
            this.isCompleted = isCompleted;
        }
        
        // Getters
        public int getProgress() { return progress; }
        public long getDownloadedBytes() { return downloadedBytes; }
        public long getTotalBytes() { return totalBytes; }
        public boolean isDownloading() { return isDownloading; }
        public boolean isCompleted() { return isCompleted; }
    }
    
    // === مهمة التحميل ===
    
    private class DownloadTask implements Runnable {
        private Library library;
        private DownloadCallback callback;
        private volatile boolean cancelled = false;
        private DownloadStatus status;
        
        public DownloadTask(Library library, DownloadCallback callback) {
            this.library = library;
            this.callback = callback;
            this.status = new DownloadStatus(0, 0, 0, true, false);
        }
        
        @Override
        public void run() {
            try {
                URL url = new URL(library.getDownloadUrl());
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(30000);
                
                // الحصول على حجم الملف
                long fileSize = connection.getContentLength();
                if (fileSize <= 0) {
                    // محاولة تقدير الحجم من الرأس
                    String contentLength = connection.getHeaderField("Content-Length");
                    fileSize = contentLength != null ? Long.parseLong(contentLength) : 0;
                }
                
                status = new DownloadStatus(0, 0, fileSize, true, false);
                
                InputStream inputStream = connection.getInputStream();
                File outputDir = getLibraryDirectory(library.getId());
                String fileName = getFileNameFromUrl(library.getDownloadUrl());
                File outputFile = new File(outputDir, fileName);
                
                FileOutputStream outputStream = new FileOutputStream(outputFile);
                
                byte[] buffer = new byte[4096];
                int bytesRead;
                long totalBytesRead = 0;
                
                while (!cancelled && (bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;
                    
                    int progress = fileSize > 0 ? (int) ((totalBytesRead * 100) / fileSize) : 0;
                    status = new DownloadStatus(progress, totalBytesRead, fileSize, true, false);
                    
                    // تحديث الـ UI
                    if (callback != null) {
                        callback.onProgress(library.getId(), progress, totalBytesRead, fileSize);
                    }
                }
                
                outputStream.flush();
                outputStream.close();
                inputStream.close();
                connection.disconnect();
                
                if (!cancelled) {
                    // إذا كان ملف مضغوط، فكه
                    if (fileName.endsWith(".zip") || fileName.endsWith(".tar.gz") || fileName.endsWith(".tgz")) {
                        extractArchive(outputFile, outputDir);
                    }
                    
                    status = new DownloadStatus(100, fileSize, fileSize, false, true);
                    activeDownloads.remove(library.getId());
                    
                    if (callback != null) {
                        callback.onSuccess(library.getId(), outputFile.getAbsolutePath());
                    }
                    
                    // تحديث قائمة المكتبات المحملة
                    downloadedLibraries.put(library.getId(), library);
                    
                } else {
                    // حذف الملف غير المكتمل
                    outputFile.delete();
                    activeDownloads.remove(library.getId());
                }
                
            } catch (Exception e) {
                Log.e(TAG, "Error downloading library: " + library.getId(), e);
                status = new DownloadStatus(0, 0, 0, false, false);
                activeDownloads.remove(library.getId());
                
                if (callback != null) {
                    callback.onError(library.getId(), "خطأ في التحميل: " + e.getMessage());
                }
            }
        }
        
        public void cancel() {
            cancelled = true;
        }
        
        public DownloadStatus getStatus() {
            return status;
        }
        
        private String getFileNameFromUrl(String url) {
            try {
                URL urlObj = new URL(url);
                String path = urlObj.getPath();
                return path.substring(path.lastIndexOf('/') + 1);
            } catch (Exception e) {
                return "library_" + System.currentTimeMillis();
            }
        }
        
        private void extractArchive(File archiveFile, File outputDir) throws IOException {
            if (archiveFile.getName().endsWith(".zip")) {
                extractZip(archiveFile, outputDir);
            }
            // يمكن إضافة دعم لـ tar.gz لاحقاً
        }
        
        private void extractZip(File zipFile, File outputDir) throws IOException {
            ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile));
            ZipEntry entry;
            
            while ((entry = zis.getNextEntry()) != null) {
                File newFile = new File(outputDir, entry.getName());
                
                // منع Directory Traversal
                String canonicalDestPath = outputDir.getCanonicalPath();
                String canonicalEntryPath = newFile.getCanonicalPath();
                
                if (!canonicalEntryPath.startsWith(canonicalDestPath + File.separator)) {
                    throw new SecurityException("المسار خارج المجلد المخصص");
                }
                
                if (entry.isDirectory()) {
                    newFile.mkdirs();
                } else {
                    // إنشاء المجلدات الأم
                    newFile.getParentFile().mkdirs();
                    
                    // استخراج الملف
                    FileOutputStream fos = new FileOutputStream(newFile);
                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        fos.write(buffer, 0, len);
                    }
                    fos.close();
                }
                zis.closeEntry();
            }
            zis.close();
            
            // حذف ملف الـ ZIP بعد الاستخراج
            zipFile.delete();
        }
    }
}