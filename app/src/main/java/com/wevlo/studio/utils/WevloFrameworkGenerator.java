package com.wevlo.studio.utils;

import java.util.LinkedHashMap;
import java.util.Map;

public class WevloFrameworkGenerator {
    public static Map<String, String> buildStarterFiles(String framework, String appName, String pkg, int verCode, String verName) {
        Map<String, String> files = new LinkedHashMap<>();
        String pkgPath = pkg.replace(".", "/");
        String nl = "\n";

        if ("flutter".equalsIgnoreCase(framework)) {
            files.put("pubspec.yaml", "name: wevlo_flutter_app" + nl + "version: " + verName + "+" + verCode + nl + "environment:" + nl + "  sdk: '>=3.2.0 <4.0.0'" + nl + "dependencies:" + nl + "  flutter:" + nl + "    sdk: flutter" + nl);
            files.put("lib/main.dart", "import 'package:flutter/material.dart';" + nl + "void main() => runApp(MaterialApp(home: Scaffold(appBar: AppBar(title: Text('" + appName + "')), body: Center(child: Text('Hello " + appName + "')))));" + nl);
        } else if ("capacitor".equalsIgnoreCase(framework)) {
            files.put("package.json", "{\"name\":\"wevlo-cap\",\"version\":\"" + verName + "\",\"dependencies\":{\"@capacitor/core\":\"^6.1.0\",\"@capacitor/android\":\"^6.1.0\",\"@capacitor/cli\":\"^6.1.0\"}}");
            files.put("capacitor.config.json", "{\"appId\":\"" + pkg + "\",\"appName\":\"" + appName + "\",\"webDir\":\"www\"}");
            files.put("www/index.html", "<!DOCTYPE html><html><body><h1>" + appName + "</h1></body></html>");
        } else if ("python".equalsIgnoreCase(framework)) {
            files.put("main.py", "from kivy.app import App" + nl + "from kivy.uix.label import Label" + nl + "class MainApp(App):" + nl + "    def build(self): return Label(text='Hello " + appName + "')" + nl + "MainApp().run()" + nl);
            files.put("buildozer.spec", "[app]" + nl + "title = " + appName + nl + "package.name = wevlopy" + nl + "package.domain = " + pkg + nl + "version = " + verName + nl + "requirements = python3,kivy" + nl);
        } else {
            files.put("settings.gradle", "pluginManagement { repositories { gradlePluginPortal(); google(); mavenCentral() } }" + nl + "dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }" + nl + "rootProject.name = \"WevloApp\"" + nl + "include ':app'");
            files.put("build.gradle", "plugins { id 'com.android.application' version '8.5.2' apply false }");
            files.put("gradle.properties", "org.gradle.jvmargs=-Xmx2048m" + nl + "android.useAndroidX=true" + nl + "android.nonTransitiveRClass=true");
            files.put("app/build.gradle", "plugins { id 'com.android.application' }" + nl + "android {" + nl + "    namespace '" + pkg + "'" + nl + "    compileSdk 34" + nl + "    defaultConfig { applicationId \"" + pkg + "\"; minSdk 24; targetSdk 34; versionCode " + verCode + "; versionName \"" + verName + "\" }" + nl + "    compileOptions { sourceCompatibility JavaVersion.VERSION_17; targetCompatibility JavaVersion.VERSION_17 }" + nl + "}" + nl + "dependencies { implementation 'androidx.appcompat:appcompat:1.7.0'; implementation 'com.google.android.material:material:1.12.0' }");
            files.put("app/src/main/AndroidManifest.xml", "<?xml version=\"1.0\" encoding=\"utf-8\"?>" + nl + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">" + nl + "    <uses-permission android:name=\"android.permission.INTERNET\" />" + nl + "    <application android:label=\"" + appName + "\" android:usesCleartextTraffic=\"true\">" + nl + "        <activity android:name=\".MainActivity\" android:exported=\"true\">" + nl + "            <intent-filter><action android:name=\"android.intent.action.MAIN\" /><category android:name=\"android.intent.category.LAUNCHER\" /></intent-filter>" + nl + "        </activity>" + nl + "    </application>" + nl + "</manifest>");
            files.put("app/src/main/res/layout/activity_main.xml", "<?xml version=\"1.0\" encoding=\"utf-8\"?>" + nl + "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\" android:layout_width=\"match_parent\" android:layout_height=\"match_parent\" android:orientation=\"vertical\" android:gravity=\"center\">" + nl + "    <TextView android:layout_width=\"wrap_content\" android:layout_height=\"wrap_content\" android:text=\"Hello " + appName + "!\" />" + nl + "    <Button android:layout_width=\"wrap_content\" android:layout_height=\"wrap_content\" android:text=\"Get Started\" />" + nl + "</LinearLayout>");
            files.put("app/src/main/java/" + pkgPath + "/MainActivity.java", "package " + pkg + ";" + nl + "import android.app.Activity;" + nl + "import android.os.Bundle;" + nl + "public class MainActivity extends Activity {" + nl + "    @Override protected void onCreate(Bundle b) {" + nl + "        super.onCreate(b);" + nl + "        setContentView(R.layout.activity_main);" + nl + "    }" + nl + "}");
        }
        files.put(".github/workflows/build-apk.yml", buildUniversalWorkflowYaml());
        return files;
    }

    public static String buildUniversalWorkflowYaml() {
        String nl = "\n";
        return "name: Wevlo Universal Cloud APK Builder" + nl +
               "on:" + nl + "  push: { branches: [ main, master ] }" + nl + "  workflow_dispatch:" + nl +
               "permissions: { contents: write }" + nl +
               "jobs:" + nl + "  build-android-apk:" + nl + "    runs-on: ubuntu-latest" + nl +
               "    steps:" + nl +
               "      - uses: actions/checkout@v4" + nl +
               "      - uses: actions/setup-java@v4" + nl + "        with: { distribution: 'temurin', java-version: '17' }" + nl +
               "      - uses: android-actions/setup-android@v3" + nl +
               "      - name: Prepare Fixed Release Keystore" + nl +
               "        run: |" + nl +
               "          mkdir -p keystore" + nl +
               "          if [ ! -f keystore/wevlo_release.jks ]; then" + nl +
               "            keytool -genkeypair -v -keystore keystore/wevlo_release.jks -alias wevlokey -keyalg RSA -keysize 2048 -validity 10000 -storepass wevloStudioAppSecret2026 -keypass wevloStudioAppSecret2026 -dname \"CN=Wevlo App, OU=Studio, O=Wevlo, L=Global, ST=Studio, C=US\"" + nl +
               "            git config user.name \"Wevlo Bot\" && git config user.email \"bot@wevlo.studio\"" + nl +
               "            git add keystore/wevlo_release.jks && git commit -m \"Save permanent keystore [skip ci]\" || true" + nl +
               "            git push || true" + nl +
               "          fi" + nl +
               "      - name: Build & Sign APK" + nl +
               "        run: |" + nl +
               "          chmod +x ./gradlew || true" + nl +
               "          gradle assembleRelease" + nl +
               "      - uses: actions/upload-artifact@v4" + nl +
               "        with: { name: wevlo-app-release, path: app/build/outputs/apk/release/*.apk }" + nl;
    }
}
