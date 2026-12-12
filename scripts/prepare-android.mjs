import fs from 'node:fs';
import path from 'node:path';

const androidRoot = path.resolve('android');
const appId = 'pt.kmplay.app';
const javaFile = path.join(androidRoot, 'app/src/main/java', ...appId.split('.'), 'MainActivity.java');
const manifestFile = path.join(androidRoot, 'app/src/main/AndroidManifest.xml');

if (!fs.existsSync(androidRoot)) {
  throw new Error('A pasta android/ não existe. Executa primeiro: npm run cap:add:android');
}
if (!fs.existsSync(javaFile)) {
  throw new Error('MainActivity.java não encontrado no caminho esperado: ' + javaFile);
}
if (!fs.existsSync(manifestFile)) {
  throw new Error('AndroidManifest.xml não encontrado.');
}

const mainActivity = [
  'package ' + appId + ';',
  '',
  'import android.content.pm.ActivityInfo;',
  'import android.content.res.Configuration;',
  'import android.os.Bundle;',
  'import com.getcapacitor.BridgeActivity;',
  '',
  'public class MainActivity extends BridgeActivity {',
  '    @Override',
  '    public void onCreate(Bundle savedInstanceState) {',
  '        super.onCreate(savedInstanceState);',
  '        int deviceType = getResources().getConfiguration().uiMode & Configuration.UI_MODE_TYPE_MASK;',
  '        boolean isAndroidTv = deviceType == Configuration.UI_MODE_TYPE_TELEVISION;',
  '        boolean isLargeTablet = getResources().getConfiguration().smallestScreenWidthDp >= 600;',
  '        if (isAndroidTv || isLargeTablet) {',
  '            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);',
  '        }',
  '    }',
  '}',
  ''
].join('\n');
fs.writeFileSync(javaFile, mainActivity, 'utf8');

let manifest = fs.readFileSync(manifestFile, 'utf8');
if (!manifest.includes('android.software.leanback')) {
  manifest = manifest.replace(
    '<application',
    '    <uses-feature android:name="android.software.leanback" android:required="false" />\\n    <uses-feature android:name="android.hardware.touchscreen" android:required="false" />\\n\\n    <application'
  );
}
if (!manifest.includes('android.intent.category.LEANBACK_LAUNCHER')) {
  const launcher = /(<intent-filter>[\\s\\S]*?android\\.intent\\.category\\.LAUNCHER[\\s\\S]*?<\\/intent-filter>)/;
  if (launcher.test(manifest)) {
    manifest = manifest.replace(
      launcher,
      '$1\\n            <intent-filter>\\n                <action android:name="android.intent.action.MAIN" />\\n                <category android:name="android.intent.category.LEANBACK_LAUNCHER" />\\n            </intent-filter>'
    );
  } else {
    throw new Error('Não foi encontrado o intent-filter LAUNCHER no AndroidManifest.xml.');
  }
}
fs.writeFileSync(manifestFile, manifest, 'utf8');
console.log('Android preparado: orientação horizontal em TV/tablet e launcher Android TV.');
