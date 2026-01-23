#!/data/data/com.termux/files/usr/bin/bash
set -e

REPO_URL="https://github.com/ziz8ucrystal-hub/Baytlin-IDE.git"
BRANCH="main"

echo "🚀 Starting GitHub upload..."

# تهيئة git لو غير موجود
if [ ! -d ".git" ]; then
  git init
fi

# إعداد الاسم والبريد (محلي)
git config user.name "ziz8ucrystal-hub"
git config user.email "ziz8ucrystal-hub@users.noreply.github.com"

# إضافة الملفات
git add .

# commit لو فيه تغييرات
if git diff --cached --quiet; then
  echo "ℹ️ Nothing new to commit"
else
  git commit -m "Initial commit"
fi

# الفرع
git branch -M "$BRANCH"

# الريموت
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REPO_URL"
else
  git remote add origin "$REPO_URL"
fi

# الرفع
echo "📤 Pushing to GitHub (سيطلب token الآن)..."
git push -u origin "$BRANCH"

echo
echo "✅ DONE: Upload finished successfully"
echo "🔒 الآن احذف الـ Token يدويًا من GitHub متى ما حبيت"