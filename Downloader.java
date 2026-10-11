import java.io.*; import java.net.*; import javax.net.ssl.*; import java.security.cert.*;
public class Downloader {
    public static void main(String[] args) throws Exception {
        TrustManager[] trustAll = new TrustManager[]{new X509TrustManager(){
            public X509Certificate[] getAcceptedIssuers(){return null;}
            public void checkClientTrusted(X509Certificate[] c, String a){}
            public void checkServerTrusted(X509Certificate[] c, String a){}
        }};
        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(null, trustAll, new java.security.SecureRandom());
        HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
        HttpsURLConnection.setDefaultHostnameVerifier((h, s) -> true);
        URL u = new URL("https://services.gradle.org/distributions/gradle-8.2.2-bin.zip");
        HttpURLConnection conn = (HttpURLConnection) u.openConnection();
        conn.setInstanceFollowRedirects(true);
        while (conn.getResponseCode() == 301 || conn.getResponseCode() == 302) {
            String next = conn.getHeaderField("Location");
            conn = (HttpURLConnection) new URL(next).openConnection();
        }
        try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream("gradle-8.2.2-bin.zip")) {
            byte[] b = new byte[8192]; int r;
            while ((r = in.read(b)) != -1) out.write(b, 0, r);
        }
        System.out.println("Η λήψη ολοκληρώθηκε επιτυχώς!");
    }
}
