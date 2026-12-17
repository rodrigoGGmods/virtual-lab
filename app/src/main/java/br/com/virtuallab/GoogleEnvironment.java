package br.com.virtuallab;

import android.content.Context;
import android.content.pm.*;

/** Local component inventory, not an attestation client, token verifier or Integrity verdict. */
final class GoogleEnvironment {
    private GoogleEnvironment() { }
    static String report(Context context) {
        return component(context, "com.google.android.gms", "Google Play Services")
            + "\n" + component(context, "com.android.vending", "Google Play Store")
            + "\n\nPlay Integrity dos aplicativos convidados: não validado."
            + "\nO runtime atual executa o código sob o UID do Virtual Lab e ainda não fornece uma identidade Android própria para o aplicativo hospedado."
            + "\nNenhuma consulta à API Play Integrity foi feita. A presença dos serviços Google não comprova certificação do dispositivo nem integridade aprovada.";
    }
    private static String component(Context context, String packageName, String label) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(packageName, 0);
            String version = info.versionName == null ? "versão não informada" : info.versionName;
            boolean enabled = info.applicationInfo != null && info.applicationInfo.enabled;
            return label + ": " + (enabled ? "instalado" : "instalado, desativado") + " • " + version;
        } catch (PackageManager.NameNotFoundException error) {
            return label + ": não encontrado ou não visível para este aplicativo";
        } catch (RuntimeException error) {
            return label + ": consulta indisponível (" + error.getClass().getSimpleName() + ")";
        }
    }
}
