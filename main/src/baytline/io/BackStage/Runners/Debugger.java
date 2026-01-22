package baytline.io.BackStage.Runners;

import android.content.Context;
import android.util.Log;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/**
 * مصحح أخطاء Baytline IDE (SBDP Style)
 * مرتبط بـ: PreViewRunner, StepCodeRunner, BuildOff, Home.kt
 */
public class Debugger {
    
    private static final String TAG = "BaytlineDebugger";
    private static final int MAX_STACK_DEPTH = 100;
    private static final int TIMEOUT_SECONDS = 30;
    
    // === حالة المصحح ===
    private enum DebugState {
        IDLE,           // غير نشط
        RUNNING,        // جاري التنفيذ
        PAUSED,         // متوقف مؤقتاً
        STEPPING,       // خطوة بخطوة
        BREAKPOINT,     // عند نقطة توقف
        ERROR,          // خطأ
        COMPLETED       // مكتمل
    }
    
    // === تكوين المصحح ===
    public static class DebugConfig {
        public boolean enableStepByStep = true;
        public boolean showVariableValues = true;
        public boolean catchExceptions = true;
        public int maxExecutionTime = TIMEOUT_SECONDS;
        public List<String> breakpoints = new ArrayList<>();
        public Map<String, Object> watchVariables = new HashMap<>();
    }
    
    // === نتيجة التصحيح ===
    public static class DebugResult {
        public boolean success;
        public String output;
        public List<DebugStep> steps;
        public List<DebugError> errors;
        public Map<String, Object> variables;
        public long executionTime;
        public int lineCount;
        
        public DebugResult() {
            this.steps = new ArrayList<>();
            this.errors = new ArrayList<>();
            this.variables = new HashMap<>();
        }
    }
    
    // === خطوة تصحيح ===
    public static class DebugStep {
        public int lineNumber;
        public String code;
        public Map<String, Object> variables;
        public String result;
        public long timestamp;
        
        public DebugStep(int lineNumber, String code) {
            this.lineNumber = lineNumber;
            this.code = code;
            this.variables = new HashMap<>();
            this.timestamp = System.currentTimeMillis();
        }
    }
    
    // === خطأ تصحيح ===
    public static class DebugError {
        public int lineNumber;
        public String errorType;
        public String message;
        public String suggestion;
        
        public DebugError(int lineNumber, String errorType, String message) {
            this.lineNumber = lineNumber;
            this.errorType = errorType;
            this.message = message;
            this.suggestion = generateSuggestion(errorType, message);
        }
        
        private String generateSuggestion(String type, String message) {
            switch (type) {
                case "SyntaxError":
                    return "تحقق من الأقواس والفاصلة المنقوطة";
                case "ReferenceError":
                    return "المتغير غير معرف، تحقق من التهجئة";
                case "TypeError":
                    return "نوع البيانات غير متطابق";
                case "RangeError":
                    return "القيمة خارج النطاق المسموح";
                case "TimeoutError":
                    return "الكود يستغرق وقتاً طويلاً، تحقق من الحلقات اللانهائية";
                default:
                    return "راجع بناء الجملة والتنسيق";
            }
        }
    }
    
    // === المتغيرات الداخلية ===
    private DebugState currentState = DebugState.IDLE;
    private DebugConfig config;
    private ExecutorService executor;
    private List<DebugStep> stepHistory;
    private Map<String, Object> variableStore;
    private int currentLine;
    private String currentCode;
    
    // === البناء والتهيئة ===
    public Debugger() {
        this.config = new DebugConfig();
        this.executor = Executors.newSingleThreadExecutor();
        this.stepHistory = new ArrayList<>();
        this.variableStore = new HashMap<>();
        this.currentLine = 0;
    }
    
    public Debugger(DebugConfig config) {
        this.config = config;
        this.executor = Executors.newSingleThreadExecutor();
        this.stepHistory = new ArrayList<>();
        this.variableStore = new HashMap<>();
        this.currentLine = 0;
    }
    
    // === واجهة SBDP الرئيسية ===
    
    /**
     * تصحيح الكود مع خيار الخطوة بخطوة
     */
    public DebugResult debugCode(String code, Context context) {
        return debugCode(code, context, false);
    }
    
    /**
     * تصحيح الكود (الواجهة الرئيسية لـ Home.kt)
     */
    public DebugResult debugCode(String code, Context context, boolean stepByStep) {
        Log.d(TAG, "بدء تصحيح الكود، الطول: " + code.length());
        
        DebugResult result = new DebugResult();
        currentState = DebugState.RUNNING;
        currentCode = code;
        stepHistory.clear();
        variableStore.clear();
        
        try {
            // تحضير الكود للتصحيح
            String preparedCode = prepareCodeForDebugging(code);
            result.lineCount = countLines(preparedCode);
            
            // تقسيم الكود إلى خطوات
            List<String> codeSteps = splitCodeIntoSteps(preparedCode);
            
            if (stepByStep && config.enableStepByStep) {
                // وضع الخطوة بخطوة
                result = debugStepByStep(codeSteps, context);
            } else {
                // وضع التنفيذ الكامل مع تتبع
                result = debugWithTracing(codeSteps, context);
            }
            
            currentState = DebugState.COMPLETED;
            
        } catch (Exception e) {
            Log.e(TAG, "خطأ في التصحيح: " + e.getMessage());
            currentState = DebugState.ERROR;
            result.success = false;
            result.errors.add(new DebugError(
                currentLine, 
                "DebuggerError", 
                e.getMessage()
            ));
        }
        
        result.steps = new ArrayList<>(stepHistory);
        result.variables = new HashMap<>(variableStore);
        
        return result;
    }
    
    /**
     * تصحيح الكود الحالي من التخزين (لـ Home.kt)
     */
    public DebugResult debugCurrentCode(Context context) {
        String currentCode = loadCurrentCode(context);
        if (currentCode == null || currentCode.trim().isEmpty()) {
            DebugResult result = new DebugResult();
            result.success = false;
            result.errors.add(new DebugError(
                0, "NoCodeError", "لا يوجد كود حالي للتصحيح"
            ));
            return result;
        }
        
        return debugCode(currentCode, context, true);
    }
    
    /**
     * التحقق إذا كان التصحيح متاحاً (لـ Home.kt)
     */
    public boolean canDebugCurrentCode(Context context) {
        String code = loadCurrentCode(context);
        return code != null && code.length() > 10; // على الأقل 10 أحرف
    }
    
    // === طرق التصحيح الداخلية ===
    
    private DebugResult debugStepByStep(List<String> steps, Context context) {
        DebugResult result = new DebugResult();
        currentLine = 0;
        
        for (String step : steps) {
            currentLine++;
            
            // التحقق من نقاط التوقف
            if (config.breakpoints.contains(String.valueOf(currentLine))) {
                currentState = DebugState.BREAKPOINT;
                result.steps.add(createDebugStep(currentLine, step));
                // هنا يمكن إضافة انتظار للمستخدم
                continue;
            }
            
            if (currentState == DebugState.PAUSED) {
                break;
            }
            
            // تنفيذ الخطوة
            DebugStep debugStep = executeStep(step, currentLine, context);
            stepHistory.add(debugStep);
            
            // تحديث المتغيرات
            variableStore.putAll(debugStep.variables);
            
            // التحقق من الأخطاء
            if (debugStep.result.startsWith("Error:")) {
                result.errors.add(new DebugError(
                    currentLine,
                    extractErrorType(debugStep.result),
                    debugStep.result
                ));
            }
            
            // إضافة للمراقبة
            if (config.showVariableValues) {
                updateWatchVariables();
            }
            
            currentState = DebugState.STEPPING;
        }
        
        result.success = result.errors.isEmpty();
        result.output = buildOutputFromSteps(stepHistory);
        result.executionTime = calculateExecutionTime();
        
        return result;
    }
    
    private DebugResult debugWithTracing(List<String> steps, Context context) {
        DebugResult result = new DebugResult();
        StringBuilder output = new StringBuilder();
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < steps.size(); i++) {
            String step = steps.get(i);
            int lineNum = i + 1;
            
            try {
                // تنفيذ الخطوة مع مهلة زمنية
                Future<String> future = executor.submit(() -> executeStepInline(step, context));
                
                String stepResult = future.get(config.maxExecutionTime, TimeUnit.SECONDS);
                output.append(stepResult).append("\n");
                
                // تسجيل الخطوة الناجحة
                DebugStep debugStep = new DebugStep(lineNum, step);
                debugStep.result = stepResult;
                stepHistory.add(debugStep);
                
                // استخراج المتغيرات
                extractVariablesFromStep(step, stepResult);
                
            } catch (TimeoutException e) {
                result.errors.add(new DebugError(
                    lineNum, 
                    "TimeoutError", 
                    "الخطوة تجاوزت المهلة الزمنية"
                ));
                break;
            } catch (Exception e) {
                result.errors.add(new DebugError(
                    lineNum, 
                    e.getClass().getSimpleName(), 
                    e.getMessage()
                ));
                // يمكن الاستمرار أو التوقف
                if (!config.catchExceptions) break;
            }
        }
        
        result.success = result.errors.isEmpty();
        result.output = output.toString();
        result.executionTime = System.currentTimeMillis() - startTime;
        
        return result;
    }
    
    // === دوال التنفيذ ===
    
    private DebugStep executeStep(String code, int lineNumber, Context context) {
        DebugStep step = new DebugStep(lineNumber, code);
        
        try {
            // تنفيذ الكود في سياق آمن
            String result = executeJavaScript(code, context);
            step.result = result;
            
            // استخراج المتغيرات المعلنة
            Map<String, Object> vars = extractDeclaredVariables(code, result);
            step.variables.putAll(vars);
            variableStore.putAll(vars);
            
        } catch (Exception e) {
            step.result = "Error: " + e.getMessage();
        }
        
        return step;
    }
    
    private String executeStepInline(String code, Context context) {
        try {
            return executeJavaScript(code, context);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
    
    private String executeJavaScript(String code, Context context) {
        // تنفيذ JavaScript باستخدام Android's WebView أو محرك JS
        // هذا تنفيذ مبسط، يمكن استبداله بـ Rhino أو J2V8 لاحقاً
        
        // إزالة التعليقات
        String cleanCode = code.replaceAll("//.*", "")
                              .replaceAll("/\\*.*?\\*/", "");
        
        // التحقق من بناء الجملة الأساسي
        if (!isSyntaxValid(cleanCode)) {
            throw new RuntimeException("SyntaxError: بناء الجملة غير صحيح");
        }
        
        // محاكاة التنفيذ للأنواع البسيطة
        return simulateJavaScriptExecution(cleanCode);
    }
    
    private String simulateJavaScriptExecution(String code) {
        // محاكاة بسيطة لنتائج JavaScript
        // يمكن استبدالها بمحرك JS حقيقي
        
        code = code.trim();
        
        // التعامل مع console.log
        if (code.startsWith("console.log")) {
            String content = code.substring("console.log".length() + 1, code.length() - 1);
            return "log: " + evaluateExpression(content);
        }
        
        // التعامل مع تعريف المتغيرات
        if (code.matches("^(var|let|const)\\s+\\w+\\s*=.*")) {
            String varName = code.split("\\s+")[1].split("=")[0].trim();
            String value = code.split("=")[1].trim();
            variableStore.put(varName, evaluateExpression(value));
            return "defined: " + varName + " = " + variableStore.get(varName);
        }
        
        // التعامل مع التعيين
        if (code.matches("^\\w+\\s*=.*")) {
            String varName = code.split("=")[0].trim();
            String value = code.split("=")[1].trim();
            variableStore.put(varName, evaluateExpression(value));
            return "assigned: " + varName + " = " + variableStore.get(varName);
        }
        
        // التعامل مع العبارات الشرطية
        if (code.startsWith("if") || code.startsWith("for") || code.startsWith("while")) {
            return "control statement executed";
        }
        
        // التعامل مع الدوال
        if (code.matches("^function\\s+\\w+\\s*\\(.*\\)\\s*\\{?$")) {
            String funcName = code.split("\\s+")[1].split("\\(")[0].trim();
            return "function defined: " + funcName;
        }
        
        // التعامل مع العودية
        if (code.matches("^return\\s+.*")) {
            String returnValue = code.substring(6).trim();
            return "return: " + evaluateExpression(returnValue);
        }
        
        // التعبيرات الحسابية
        try {
            Object result = evaluateExpression(code);
            return String.valueOf(result);
        } catch (Exception e) {
            return "executed: " + code;
        }
    }
    
    private Object evaluateExpression(String expression) {
        expression = expression.trim();
        
        // إذا كان متغيراً
        if (variableStore.containsKey(expression)) {
            return variableStore.get(expression);
        }
        
        // إذا كان نصاً
        if (expression.matches("^['\"].*['\"]$")) {
            return expression.substring(1, expression.length() - 1);
        }
        
        // إذا كان رقمياً
        if (expression.matches("^-?\\d+(\\.\\d+)?$")) {
            if (expression.contains(".")) {
                return Double.parseDouble(expression);
            } else {
                return Integer.parseInt(expression);
            }
        }
        
        // إذا كان boolean
        if (expression.equals("true") || expression.equals("false")) {
            return Boolean.parseBoolean(expression);
        }
        
        // إذا كان null أو undefined
        if (expression.equals("null") || expression.equals("undefined")) {
            return null;
        }
        
        // التعبيرات الحسابية البسيطة
        if (expression.matches(".*[+\\-*/].*")) {
            try {
                // استبدال المتغيرات بقيمها
                String processed = expression;
                for (Map.Entry<String, Object> entry : variableStore.entrySet()) {
                    processed = processed.replace(entry.getKey(), entry.getValue().toString());
                }
                
                // استخدام آلة حسابية بسيطة
                ScriptEngineManager manager = new ScriptEngineManager();
                ScriptEngine engine = manager.getEngineByName("JavaScript");
                return engine.eval(processed);
            } catch (Exception e) {
                return expression;
            }
        }
        
        return expression;
    }
    
    // === دوال المساعدة ===
    
    private String prepareCodeForDebugging(String code) {
        // تنظيف الكود وتحضيره للتصحيح
        StringBuilder prepared = new StringBuilder();
        String[] lines = code.split("\n");
        
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (!line.isEmpty() && !line.startsWith("//")) {
                prepared.append(line);
                if (!line.endsWith("{") && !line.endsWith("}") && 
                    !line.endsWith(";") && !line.matches(".*[{};]$")) {
                    prepared.append(";");
                }
                prepared.append("\n");
            }
        }
        
        return prepared.toString();
    }
    
    private List<String> splitCodeIntoSteps(String code) {
        List<String> steps = new ArrayList<>();
        StringBuilder currentStep = new StringBuilder();
        int braceCount = 0;
        
        String[] lines = code.split("\n");
        for (String line : lines) {
            currentStep.append(line).append("\n");
            
            // عد الأقواس
            braceCount += countOccurrences(line, '{');
            braceCount -= countOccurrences(line, '}');
            
            // إذا انتهت العبارة وكل الأقواس مغلقة
            if (line.trim().endsWith(";") && braceCount == 0) {
                steps.add(currentStep.toString().trim());
                currentStep = new StringBuilder();
            }
        }
        
        // إضافة ما تبقى
        if (currentStep.length() > 0) {
            steps.add(currentStep.toString().trim());
        }
        
        return steps;
    }
    
    private int countLines(String code) {
        return code.split("\n").length;
    }
    
    private int countOccurrences(String str, char ch) {
        int count = 0;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == ch) count++;
        }
        return count;
    }
    
    private boolean isSyntaxValid(String code) {
        // تحقق أساسي من بناء الجملة
        try {
            // عد الأقواس
            int openBraces = countOccurrences(code, '{');
            int closeBraces = countOccurrences(code, '}');
            int openParens = countOccurrences(code, '(');
            int closeParens = countOccurrences(code, ')');
            int openBrackets = countOccurrences(code, '[');
            int closeBrackets = countOccurrences(code, ']');
            
            if (openBraces != closeBraces) return false;
            if (openParens != closeParens) return false;
            if (openBrackets != closeBrackets) return false;
            
            // تحقق من الفواصل المنقوطة في الأماكن الصحيحة
            String[] lines = code.split("\n");
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.endsWith(";") && 
                    !trimmed.endsWith("{") && !trimmed.endsWith("}") &&
                    !trimmed.matches(".*[{};]$") && !trimmed.startsWith("//")) {
                    // يمكن أن يكون سطراً صحيحاً (مثل if, for, function)
                    if (!trimmed.matches("^(if|for|while|function|else|return)\\b.*")) {
                        return false;
                    }
                }
            }
            
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Map<String, Object> extractDeclaredVariables(String code, String result) {
        Map<String, Object> variables = new HashMap<>();
        
        // البحث عن تعريفات المتغيرات
        Pattern varPattern = Pattern.compile("(var|let|const)\\s+(\\w+)\\s*=\\s*(.+)");
        Matcher varMatcher = varPattern.matcher(code);
        
        while (varMatcher.find()) {
            String varName = varMatcher.group(2);
            String valueStr = varMatcher.group(3).replace(";", "").trim();
            
            try {
                Object value = evaluateExpression(valueStr);
                variables.put(varName, value);
            } catch (Exception e) {
                variables.put(varName, valueStr);
            }
        }
        
        // البحث عن تعيينات المتغيرات
        Pattern assignPattern = Pattern.compile("(\\w+)\\s*=\\s*(.+)");
        Matcher assignMatcher = assignPattern.matcher(code);
        
        while (assignMatcher.find()) {
            String varName = assignMatcher.group(1);
            if (!varName.matches("^(if|for|while|function|return)$")) {
                String valueStr = assignMatcher.group(2).replace(";", "").trim();
                
                try {
                    Object value = evaluateExpression(valueStr);
                    variables.put(varName, value);
                } catch (Exception e) {
                    variables.put(varName, valueStr);
                }
            }
        }
        
        return variables;
    }
    
    private void extractVariablesFromStep(String step, String result) {
        // يمكن تحسين هذا لاستخراج المتغيرات من النتيجة
        if (result.startsWith("defined:") || result.startsWith("assigned:")) {
            String[] parts = result.split("=");
            if (parts.length == 2) {
                String varName = parts[0].split(":")[1].trim();
                String valueStr = parts[1].trim();
                
                try {
                    Object value = evaluateExpression(valueStr);
                    variableStore.put(varName, value);
                } catch (Exception e) {
                    variableStore.put(varName, valueStr);
                }
            }
        }
    }
    
    private void updateWatchVariables() {
        // تحديث المتغيرات تحت المراقبة
        for (Map.Entry<String, Object> entry : variableStore.entrySet()) {
            if (config.watchVariables.containsKey(entry.getKey())) {
                config.watchVariables.put(entry.getKey(), entry.getValue());
            }
        }
    }
    
    private String extractErrorType(String errorMessage) {
        if (errorMessage.contains("SyntaxError")) return "SyntaxError";
        if (errorMessage.contains("ReferenceError")) return "ReferenceError";
        if (errorMessage.contains("TypeError")) return "TypeError";
        if (errorMessage.contains("RangeError")) return "RangeError";
        if (errorMessage.contains("Timeout")) return "TimeoutError";
        return "UnknownError";
    }
    
    private DebugStep createDebugStep(int lineNumber, String code) {
        DebugStep step = new DebugStep(lineNumber, code);
        step.variables = new HashMap<>(variableStore);
        return step;
    }
    
    private String buildOutputFromSteps(List<DebugStep> steps) {
        StringBuilder output = new StringBuilder();
        for (DebugStep step : steps) {
            if (step.result != null && !step.result.isEmpty()) {
                output.append("[").append(step.lineNumber).append("] ")
                      .append(step.result).append("\n");
            }
        }
        return output.toString();
    }
    
    private long calculateExecutionTime() {
        if (stepHistory.isEmpty()) return 0;
        
        long first = stepHistory.get(0).timestamp;
        long last = stepHistory.get(stepHistory.size() - 1).timestamp;
        return last - first;
    }
    
    // === واجهات التحكم (لـ Home.kt و StepCode.kt) ===
    
    public void pauseDebugging() {
        if (currentState == DebugState.RUNNING || currentState == DebugState.STEPPING) {
            currentState = DebugState.PAUSED;
        }
    }
    
    public void resumeDebugging() {
        if (currentState == DebugState.PAUSED || currentState == DebugState.BREAKPOINT) {
            currentState = DebugState.RUNNING;
        }
    }
    
    public void stopDebugging() {
        currentState = DebugState.IDLE;
        executor.shutdownNow();
        stepHistory.clear();
        variableStore.clear();
    }
    
    public void addBreakpoint(int lineNumber) {
        config.breakpoints.add(String.valueOf(lineNumber));
    }
    
    public void removeBreakpoint(int lineNumber) {
        config.breakpoints.remove(String.valueOf(lineNumber));
    }
    
    public void addWatchVariable(String variableName) {
        config.watchVariables.put(variableName, null);
    }
    
    public DebugState getCurrentState() {
        return currentState;
    }
    
    public List<DebugStep> getStepHistory() {
        return new ArrayList<>(stepHistory);
    }
    
    public Map<String, Object> getVariableStore() {
        return new HashMap<>(variableStore);
    }
    
    // === دوال BackStage Integration ===
    
    private String loadCurrentCode(Context context) {
        // تحميل الكود الحالي من التخزين
        try {
            File codeFile = new File(context.getExternalFilesDir(null), "Baytline/current_code.js");
            if (codeFile.exists()) {
                StringBuilder content = new StringBuilder();
                BufferedReader reader = new BufferedReader(new FileReader(codeFile));
                String line;
                
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                reader.close();
                
                return content.toString();
            }
        } catch (IOException e) {
            Log.e(TAG, "Error loading current code: " + e.getMessage());
        }
        
        return null;
    }
    
    public void saveDebugSession(Context context, String sessionName) {
        // حفظ جلسة التصحيح
        try {
            File sessionDir = new File(context.getExternalFilesDir(null), "Baytline/DebugSessions");
            if (!sessionDir.exists()) {
                sessionDir.mkdirs();
            }
            
            File sessionFile = new File(sessionDir, sessionName + ".debug");
            PrintWriter writer = new PrintWriter(sessionFile);
            
            writer.println("=== Baytline Debug Session ===");
            writer.println("Session: " + sessionName);
            writer.println("Time: " + new Date());
            writer.println("Code Length: " + currentCode.length());
            writer.println("Steps: " + stepHistory.size());
            writer.println("Errors: " + (stepHistory.stream()
                .filter(step -> step.result != null && step.result.startsWith("Error:"))
                .count()));
            
            writer.println("\n=== Steps ===");
            for (DebugStep step : stepHistory) {
                writer.println("[" + step.lineNumber + "] " + step.code);
                writer.println("   Result: " + step.result);
                if (!step.variables.isEmpty()) {
                    writer.println("   Variables: " + step.variables);
                }
            }
            
            writer.println("\n=== Variables ===");
            for (Map.Entry<String, Object> entry : variableStore.entrySet()) {
                writer.println(entry.getKey() + " = " + entry.getValue());
            }
            
            writer.close();
            
        } catch (IOException e) {
            Log.e(TAG, "Error saving debug session: " + e.getMessage());
        }
    }
    
    // === تنظيف الموارد ===
    
    public void cleanup() {
        stopDebugging();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
        stepHistory.clear();
        variableStore.clear();
    }
    
    @Override
    protected void finalize() throws Throwable {
        try {
            cleanup();
        } finally {
            super.finalize();
        }
    }
}