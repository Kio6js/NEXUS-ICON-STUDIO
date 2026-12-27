# ساخت نکسوس Compose فقط با گوشی

این بسته سورس واقعی است و APK نصب‌شدنی ندارد. سرور GitHub Actions پروژه را می‌سازد. بهتر است پروژه خصوصی بماند.

## راه اول: اتصال GitHub به ChatGPT
یک مخزن Private بساز و نام مالک/مخزن را در گفتگو بفرست. اتصال GitHub باید فعال و اجازهٔ دسترسی مخزن باید داده شده باشد. رمز، توکن یا کلید امضا را در چت نفرست.

## راه دوم: با Termux
در صورت دسترسی به Termux، سورس ZIP را در Download ذخیره کن. در خود Termux این‌ها را انجام بده. دستور gh auth ورود را در مرورگر خودت انجام می‌دهد؛ هیچ توکنی به چت نفرست.

    pkg install git gh unzip
    termux-setup-storage
    mkdir -p ~/nexus-compose-2.0.1
    unzip ~/storage/downloads/Nexus_Retro_Icons_2.0.1_Source.zip -d ~/nexus-compose-2.0.1
    cd ~/nexus-compose-2.0.1
    gh auth login --web --git-protocol https
    gh auth setup-git

یک بار مخزن خصوصی را ایجاد کن. اگر از قبل مخزن هم‌نام داری، یک نام تازه انتخاب کن و دستور را کورکورانه تکرار نکن.

    git init -b main
    git config user.name 'Nexus Studio'
    git config user.email "$(gh api user --jq '.id')+$(gh api user --jq '.login')@users.noreply.github.com"
    git add .
    git commit -m 'Nexus Renaissance Compose 2.0.1'
    gh repo create Nexus-Renaissance-Compose --private --source=. --remote=origin --push

در GitHub، تب Actions را باز کن. اجرای Nexus Compose 2.0.1 باید شروع شود. اگر شروع نشد، خودت Run workflow را بزن. پس از بیلد موفق، Artifact با نام Nexus_2.0_Compose_2.0.1_unsigned را دانلود کن و فایل APK داخل آن را در همین گفتگو بفرست. اگر بیلد شکست خورد، گزارش خطا را بفرست..

APK خروجی CI عمداً unsigned است؛ پس مستقیم نصب نمی‌شود. ابتدا باید با کلید قبلی نکسوس در محیط امن امضا و بررسی شود، تا نصب به شکل آپدیت امکان‌پذیر باشد. نسخهٔ قبلی را حذف نکن و قبل از آزمایش یک migration backup بگیر.

هیچ کلید JKS/P12 و هیچ رمز خصوصی وارد GitHub نشده است.
