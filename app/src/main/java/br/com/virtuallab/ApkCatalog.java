package br.com.virtuallab;

import android.content.Context;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Atomic package snapshots: original base and installed splits are never rewritten or resigned. */
final class ApkCatalog {
    private static final Object LOCK = new Object();
    private static final long MAX_BYTES = 1024L * 1024 * 1024;
    private static final long RESERVE = 32L * 1024 * 1024;
    private final Context context;
    private final File root;
    static final class Entry {
        final String id; final JSONObject metadata;
        Entry(String id, JSONObject metadata) { this.id = id; this.metadata = metadata; }
        String title() { return metadata.optString("label", metadata.optString("package")); }
        int partCount() { JSONArray parts = metadata.optJSONArray("artifacts"); return parts == null ? 1 : parts.length(); }
        String subtitle() { return metadata.optString("package") + "\nVersão " + metadata.optString("version") + " • " + sizeText(metadata.optLong("bytes")); }
        String details() {
            return "Nome: " + title() + "\nPacote: " + metadata.optString("package")
                + "\nVersão: " + metadata.optString("version") + " (" + metadata.optLong("versionCode") + ")"
                + "\nAndroid mínimo: API " + metadata.optInt("minSdk") + "\nAndroid alvo: API " + metadata.optInt("targetSdk")
                + "\nBibliotecas nativas: " + metadata.optString("abis") + "\nPartes: " + partCount()
                + "\nTamanho total: " + metadata.optLong("bytes") + " bytes\nIdentificador SHA-256 do conjunto:\n" + id
                + "\nCertificados SHA-256:\n" + metadata.optString("certificates")
                + "\n\nArquivos originais preservados."
                + "\nA identificação do certificado não é uma auditoria de segurança.";
        }
    }
    static final class Snapshot { final List<Entry> entries = new ArrayList<>(); final List<String> damaged = new ArrayList<>(); }
    static final class ImportResult {
        final Entry entry; final boolean duplicate;
        ImportResult(Entry entry, boolean duplicate) { this.entry=entry; this.duplicate=duplicate; }
    }
    static final class PackageFiles {
        final Entry entry; final List<File> files; final List<String> splitNames;
        PackageFiles(Entry entry,List<File> files,List<String> splitNames) { this.entry=entry;this.files=files;this.splitNames=splitNames; }
        ApplicationInfo apply(ApplicationInfo info) {
            info.sourceDir=files.get(0).getAbsolutePath(); info.publicSourceDir=info.sourceDir;
            if(files.size()>1) {
                String[] paths=new String[files.size()-1]; for(int i=1;i<files.size();i++) paths[i-1]=files.get(i).getAbsolutePath();
                info.splitSourceDirs=paths; info.splitPublicSourceDirs=paths.clone(); info.splitNames=splitNames.toArray(new String[0]);
            }
            return info;
        }
    }
    ApkCatalog(Context context) { this.context=context.getApplicationContext(); root=new File(context.getFilesDir(),"catalog-v1"); }
    Snapshot load() throws Exception {
        synchronized(LOCK) {
            ensureRoot(); recover(); Snapshot result=new Snapshot();
            for(File file:children(root)) if(file.getName().matches("[a-f0-9]{64}")) {
                try { result.entries.add(readEntry(file)); } catch(Exception error) { result.damaged.add(file.getName()); }
            }
            result.entries.sort((a,b)->{int name=a.title().compareToIgnoreCase(b.title());return name!=0?name:a.id.compareTo(b.id);});
            return result;
        }
    }
    ImportResult importApk(Uri uri,CancellationSignal cancellation) throws Exception {
        return importSources(Collections.singletonList(uri),Collections.emptyList(),null,cancellation);
    }
    ImportResult importInstalled(String name,CancellationSignal cancellation) throws Exception {
        checkCancelled(cancellation); boolean visible=false;
        for(InstalledApps.Item item:InstalledApps.list(context)) if(item.packageName.equals(name)) { visible=true;break; }
        if(!visible) throw new IOException("Este aplicativo não está disponível na lista do celular.");
        PackageInfo before=context.getPackageManager().getPackageInfo(name,signingFlags());
        ApplicationInfo app=before.applicationInfo;
        if(app==null) throw new IOException("O Android não disponibilizou os arquivos deste aplicativo.");
        List<Uri> sources=new ArrayList<>(); sources.add(Uri.fromFile(new File(app.sourceDir)));
        List<String> names=new ArrayList<>();
        if(app.splitSourceDirs!=null) for(int i=0;i<app.splitSourceDirs.length;i++) {
            sources.add(Uri.fromFile(new File(app.splitSourceDirs[i])));
            names.add(app.splitNames!=null && i<app.splitNames.length?app.splitNames[i]:"part"+i);
        }
        return importSources(sources,names,before,cancellation);
    }
    private ImportResult importSources(List<Uri> sources,List<String> splitNames,PackageInfo installed,CancellationSignal cancellation) throws Exception {
        synchronized(LOCK) {
            ensureRoot(); recover(); checkCancelled(cancellation);
            if(sources.size()>128) throw new IOException("Este conjunto tem partes demais para esta versão.");
            File stage=new File(root,".staging-"+UUID.randomUUID());
            if(!stage.mkdir()) throw new IOException("Não foi possível criar a área temporária.");
            boolean committed=false;
            try {
                JSONArray parts=new JSONArray(); long total=0; Set<String> abis=new TreeSet<>();
                for(int i=0;i<sources.size();i++) {
                    String fileName=i==0?"base.apk":String.format(Locale.ROOT,"part-%03d.apk",i);
                    File target=new File(stage,fileName); MessageDigest digest=MessageDigest.getInstance("SHA-256"); long size=0;
                    try(InputStream input=context.getContentResolver().openInputStream(sources.get(i));FileOutputStream output=new FileOutputStream(target)) {
                        if(input==null) throw new IOException("O Android não permitiu ler uma das partes do aplicativo.");
                        if(!target.setReadOnly()) throw new IOException("Não foi possível proteger o arquivo copiado.");
                        byte[] buffer=new byte[65536];int length;
                        while((length=input.read(buffer))!=-1) {
                            checkCancelled(cancellation);size+=length;total+=length;
                            if(total>MAX_BYTES) throw new IOException("Limite desta versão: 1 GB por conjunto.");
                            if(new StatFs(root.getAbsolutePath()).getAvailableBytes()<RESERVE+length) throw new IOException("Espaço insuficiente; mantenha pelo menos 32 MB livres.");
                            output.write(buffer,0,length);digest.update(buffer,0,length);
                        }
                        output.getFD().sync();
                    }
                    if(size==0) throw new IOException("Uma parte do aplicativo está vazia.");
                    collectAbis(target,abis,cancellation);
                    JSONObject part=new JSONObject();part.put("file",fileName);part.put("bytes",size);part.put("sha256",hex(digest.digest()));
                    part.put("split",i==0?"":splitNames.get(i-1));parts.put(part);
                }
                String id;
                if(parts.length()==1) id=parts.getJSONObject(0).getString("sha256");
                else {
                    MessageDigest group=MessageDigest.getInstance("SHA-256");
                    for(int i=0;i<parts.length();i++) {
                        JSONObject part=parts.getJSONObject(i);
                        group.update((part.getString("split")+"\u0000"+part.getString("sha256")+"\n").getBytes(StandardCharsets.UTF_8));
                    }
                    id=hex(group.digest());
                }
                JSONObject record=inspectBase(new File(stage,"base.apk"),id,total,abis);
                if(installed!=null) {
                    PackageInfo after=context.getPackageManager().getPackageInfo(installed.packageName,signingFlags());
                    if(!installed.packageName.equals(record.getString("package")) || version(installed)!=record.getLong("versionCode")
                        || version(installed)!=version(after) || !certificates(installed).equals(record.getString("certificates"))
                        || !certificates(installed).equals(certificates(after)) || !samePaths(installed.applicationInfo,after.applicationInfo))
                        throw new IOException("O aplicativo mudou durante a cópia. Tente novamente.");
                    record.put("label",context.getPackageManager().getApplicationLabel(installed.applicationInfo).toString());
                    record.put("installedSource",installed.packageName);
                }
                record.put("schema",2);record.put("artifacts",parts);
                File destination=new File(root,id);
                if(destination.exists()) return new ImportResult(readEntry(destination),true);
                checkCancelled(cancellation);
                try(FileOutputStream output=new FileOutputStream(new File(stage,"record.json"))) {
                    output.write(record.toString().getBytes(StandardCharsets.UTF_8));output.getFD().sync();
                }
                new File(stage,"record.json").setReadOnly();checkCancelled(cancellation);
                if(!stage.renameTo(destination)) throw new IOException("Não foi possível concluir a importação.");
                committed=true;return new ImportResult(new Entry(id,record),false);
            } finally { if(!committed) deleteTree(stage); }
        }
    }
    PackageFiles open(String id,boolean verify) throws Exception {
        synchronized(LOCK) {
            ensureRoot();validateId(id);File folder=new File(root,id);Entry entry=readEntry(folder);
            List<File> files=new ArrayList<>();List<String> names=new ArrayList<>();
            JSONArray parts=entry.metadata.optJSONArray("artifacts");
            if(parts==null) {
                File file=new File(folder,"base.apk");
                if(verify && !id.equals(GuestRuntime.sha256(file))) throw new IOException("O APK guardado foi alterado.");
                files.add(file);
            } else for(int i=0;i<parts.length();i++) {
                JSONObject part=parts.getJSONObject(i);File file=new File(folder,part.getString("file"));
                if(verify && !part.getString("sha256").equals(GuestRuntime.sha256(file))) throw new IOException("Uma parte do conjunto foi alterada.");
                files.add(file);if(i>0) names.add(part.getString("split"));
            }
            return new PackageFiles(entry,files,names);
        }
    }
    void remove(String id) throws IOException {
        synchronized(LOCK) {
            ensureRoot();validateId(id);File entry=new File(root,id);if(!entry.exists()) return;
            File trash=new File(root,".trash-"+UUID.randomUUID());
            if(!entry.renameTo(trash)) throw new IOException("Não foi possível remover a cópia da biblioteca.");
            deleteTree(trash);
        }
    }
    private JSONObject inspectBase(File apk,String id,long total,Set<String> abis) throws Exception {
        PackageInfo info=context.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(),signingFlags());
        if(info==null || info.applicationInfo==null || info.packageName==null) throw new IOException("O Android não reconheceu um APK base válido.");
        info.applicationInfo.sourceDir=apk.getAbsolutePath();info.applicationInfo.publicSourceDir=apk.getAbsolutePath();
        String label=info.packageName;
        try { label=info.applicationInfo.loadLabel(context.getPackageManager()).toString(); } catch(RuntimeException ignored) { }
        if(label.length()>256) label=label.substring(0,256);label=label.replaceAll("[\\p{Cntrl}]"," ");
        JSONObject record=new JSONObject();record.put("schema",2);record.put("id",id);record.put("package",info.packageName);record.put("label",label);
        record.put("version",info.versionName==null?"sem nome":info.versionName);record.put("versionCode",version(info));
        record.put("bytes",total);record.put("importedAt",System.currentTimeMillis());record.put("minSdk",info.applicationInfo.minSdkVersion);record.put("targetSdk",info.applicationInfo.targetSdkVersion);
        record.put("abis",abis.isEmpty()?"nenhuma encontrada":String.join(", ",abis));record.put("certificates",certificates(info));return record;
    }
    private static void collectAbis(File apk,Set<String> abis,CancellationSignal cancellation) throws Exception {
        try(ZipFile zip=new ZipFile(apk)) {
            if(zip.getEntry("AndroidManifest.xml")==null) throw new IOException("Selecione arquivos APK válidos; arquivos APKS/XAPK ainda não são importados por este seletor.");
            Enumeration<? extends ZipEntry> entries=zip.entries();int count=0;
            while(entries.hasMoreElements()) {
                checkCancelled(cancellation);if(++count>100000) throw new IOException("Estrutura do APK não suportada nesta versão.");
                String name=entries.nextElement().getName();
                if(name.startsWith("/") || Arrays.asList(name.split("/")).contains("..")) throw new IOException("APK contém um caminho inválido.");
                String[] path=name.split("/",4);if(path.length>=3 && path[0].equals("lib") && name.endsWith(".so")) abis.add(path[1]);
            }
        } catch(ZipException error) { throw new IOException("Arquivo inválido ou APK incompleto."); }
    }
    private Entry readEntry(File folder) throws Exception {
        File metadata=new File(folder,"record.json");if(!metadata.isFile() || metadata.length()>131072) throw new IOException("Registro incompleto.");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream input=new FileInputStream(metadata)) {byte[] buffer=new byte[4096];int n;while((n=input.read(buffer))!=-1) {if(bytes.size()+n>131072) throw new IOException("Registro grande demais.");bytes.write(buffer,0,n);}}
        JSONObject record=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
        int schema=record.getInt("schema");if((schema!=1 && schema!=2) || !record.getString("id").equals(folder.getName()) || record.getString("package").isEmpty()) throw new IOException("Registro inconsistente.");
        long total=0;JSONArray parts=record.optJSONArray("artifacts");
        if(schema==1) {File base=new File(folder,"base.apk");if(!base.isFile()) throw new IOException("APK ausente.");total=base.length();}
        else {
            if(parts==null || parts.length()<1 || parts.length()>128) throw new IOException("Conjunto incompleto.");
            for(int i=0;i<parts.length();i++) {
                JSONObject part=parts.getJSONObject(i);String name=part.getString("file");
                if(!name.equals(i==0?"base.apk":String.format(Locale.ROOT,"part-%03d.apk",i))) throw new IOException("Nome de parte inválido.");
                if(!part.getString("sha256").matches("[a-f0-9]{64}")) throw new IOException("Hash de parte inválido.");
                File file=new File(folder,name);if(!file.isFile() || file.length()!=part.getLong("bytes")) throw new IOException("Uma parte do conjunto está ausente ou incompleta.");
                total+=file.length();
            }
        }
        if(total!=record.getLong("bytes")) throw new IOException("Tamanho do conjunto inconsistente.");
        return new Entry(folder.getName(),record);
    }
    private static long version(PackageInfo info) {return Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;}
    private static int signingFlags() {return Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;}
    private static String certificates(PackageInfo info) throws Exception {
        Signature[] values=Build.VERSION.SDK_INT>=28?(info.signingInfo==null?null:info.signingInfo.getApkContentsSigners()):info.signatures;
        if(values==null || values.length==0) throw new IOException("Não foi possível identificar o certificado do APK.");
        List<String> hashes=new ArrayList<>();for(Signature value:values) hashes.add(hex(MessageDigest.getInstance("SHA-256").digest(value.toByteArray())));Collections.sort(hashes);return String.join("\n",hashes);
    }
    private static boolean samePaths(ApplicationInfo a,ApplicationInfo b) {return a!=null && b!=null && Objects.equals(a.sourceDir,b.sourceDir) && Arrays.equals(a.splitSourceDirs,b.splitSourceDirs);}
    private void ensureRoot() throws IOException {if(!root.isDirectory() && !root.mkdirs()) throw new IOException("Biblioteca indisponível.");}
    private void recover() throws IOException {for(File file:children(root)) if(file.getName().startsWith(".staging-") || file.getName().startsWith(".trash-")) deleteTree(file);}
    private static File[] children(File file) throws IOException {File[] children=file.listFiles();if(children==null) throw new IOException("Não foi possível ler a biblioteca.");return children;}
    private static boolean deleteTree(File file) {if(file.isDirectory()) {File[] children=file.listFiles();if(children==null) return false;for(File child:children) if(!deleteTree(child)) return false;}return !file.exists() || file.delete();}
    private static void validateId(String id) throws IOException {if(id==null || !id.matches("[a-f0-9]{64}")) throw new IOException("Identificador inválido.");}
    private static void checkCancelled(CancellationSignal signal) throws InterruptedIOException {if(Thread.currentThread().isInterrupted() || signal.isCanceled()) throw new InterruptedIOException("Importação interrompida.");}
    static String sizeText(long bytes) {return String.format(Locale.ROOT,"%.2f MB",bytes/1048576.0);}
    private static String hex(byte[] bytes) {StringBuilder result=new StringBuilder();for(byte value:bytes) result.append(String.format(Locale.ROOT,"%02x",value&255));return result.toString();}
}
