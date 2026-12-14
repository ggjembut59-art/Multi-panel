#!/usr/bin/env bash
# Multi Panel: panel pintasan aplikasi melayang.
set -e
DIR=android/app/src/main/java/com/demo/multipanel
RES=android/app/src/main/res
mkdir -p "$DIR" "$RES/drawable" "$RES/mipmap-anydpi-v26"

cp tools/java/*.java "$DIR/"

cat > "$RES/drawable/ic_logo_bg.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:startX="54"
                android:startY="0"
                android:endX="54"
                android:endY="108"
                android:startColor="#1F2536"
                android:endColor="#090B10"
                android:type="linear" />
        </aapt:attr>
    </path>
</vector>
XML

cat > "$RES/drawable/ic_logo_fg.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#7DD3FC"
        android:strokeColor="#7DD3FC"
        android:strokeWidth="5"
        android:strokeLineJoin="round"
        android:pathData="M39,39h10v10h-10z" />
    <path
        android:fillColor="#A78BFA"
        android:strokeColor="#A78BFA"
        android:strokeWidth="5"
        android:strokeLineJoin="round"
        android:pathData="M59,39h10v10h-10z" />
    <path
        android:fillColor="#A78BFA"
        android:strokeColor="#A78BFA"
        android:strokeWidth="5"
        android:strokeLineJoin="round"
        android:pathData="M39,59h10v10h-10z" />
    <path
        android:fillColor="#8B5CF6"
        android:strokeColor="#8B5CF6"
        android:strokeWidth="5"
        android:strokeLineJoin="round"
        android:pathData="M59,59h10v10h-10z" />
</vector>
XML

for n in ic_launcher ic_launcher_round; do
cat > "$RES/mipmap-anydpi-v26/$n.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_logo_bg" />
    <foreground android:drawable="@drawable/ic_logo_fg" />
</adaptive-icon>
XML
done

python3 - <<'PY'
import re
p = 'android/app/src/main/AndroidManifest.xml'
s = open(p, encoding='utf-8').read()
if 'PanelService' not in s:
    head = ('<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />\n'
            '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />\n'
            '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />\n'
            '    <queries>\n'
            '        <intent>\n'
            '            <action android:name="android.intent.action.MAIN" />\n'
            '            <category android:name="android.intent.category.LAUNCHER" />\n'
            '        </intent>\n'
            '    </queries>\n'
            '    <application')
    svc = ('    <service android:name=".PanelService" android:exported="false" '
           'android:foregroundServiceType="specialUse">\n'
           '            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" '
           'android:value="floating_shortcuts" />\n'
           '        </service>\n'
           '    </application>')
    s = s.replace('<application', head, 1)
    s = s.replace('</application>', svc, 1)
s = s.replace('@style/AppTheme.NoActionBarLaunch', '@android:style/Theme.DeviceDefault.NoActionBar')
open(p, 'w', encoding='utf-8').write(s)

q = 'android/app/src/main/res/values/strings.xml'
t = open(q, encoding='utf-8').read()
t = re.sub(r'(<string name="app_name">).*?(</string>)', r'\1Multi Panel\2', t)
t = re.sub(r'(<string name="title_activity_main">).*?(</string>)', r'\1Multi Panel\2', t)
open(q, 'w', encoding='utf-8').write(t)
print('Multi Panel dipatch')
PY
