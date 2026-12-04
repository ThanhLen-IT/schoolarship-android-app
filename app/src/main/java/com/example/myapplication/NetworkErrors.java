package com.example.myapplication;

/** Classify transport/decoding failures without exposing response bodies, credentials or URLs. */
final class NetworkErrors {
    private NetworkErrors() {}

    static String code(Throwable error) {
        java.util.Set<Throwable> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.List<Throwable> causes = new java.util.ArrayList<>();
        for (Throwable current = error; current != null && causes.size() < 12 && seen.add(current); current = current.getCause())
            causes.add(current);
        for (Throwable cause : causes)
            if (cause instanceof java.security.cert.CertificateExpiredException || cause instanceof java.security.cert.CertificateNotYetValidException)
                return "CERTIFICATE_DATE";
        for (Throwable cause : causes)
            if (cause instanceof javax.net.ssl.SSLException || cause instanceof java.security.cert.CertificateException || cause instanceof java.security.cert.CertPathValidatorException)
                return "HTTPS_TLS";
        for (Throwable cause : causes)
            if (cause instanceof java.net.UnknownHostException) return "DNS";
        for (Throwable cause : causes)
            if (cause instanceof java.net.SocketTimeoutException || cause instanceof java.io.InterruptedIOException) return "TIMEOUT";
        for (Throwable cause : causes)
            if (cause instanceof java.net.ConnectException || cause instanceof java.net.NoRouteToHostException) return "CONNECTION";
        for (Throwable cause : causes)
            if (cause instanceof com.google.gson.JsonParseException || cause instanceof com.google.gson.stream.MalformedJsonException) return "RESPONSE_FORMAT";
        for (Throwable cause : causes)
            if (cause instanceof java.io.IOException) return "NETWORK_IO";
        return "UNEXPECTED";
    }

    static String message(Throwable error) {
        String code = code(error);
        switch (code) {
            case "CERTIFICATE_DATE":
                return "Lỗi HTTPS: chứng chỉ chưa có hiệu lực hoặc đã hết hạn. Kiểm tra ngày giờ tự động trên Android. [" + code + "]";
            case "HTTPS_TLS":
                return "Android không xác thực được kết nối HTTPS. Kiểm tra chứng chỉ và ngày giờ thiết bị. [" + code + "]";
            case "DNS":
                return "Android không phân giải được tên miền máy chủ. Kiểm tra Internet/DNS của giả lập hoặc điện thoại. [" + code + "]";
            case "TIMEOUT":
                return "Kết nối máy chủ quá thời gian chờ. Kiểm tra mạng rồi thử lại. [" + code + "]";
            case "CONNECTION":
                return "Không mở được kết nối đến máy chủ. Kiểm tra mạng, VPN/proxy và server. [" + code + "]";
            case "RESPONSE_FORMAT":
                return "Đã nhận phản hồi nhưng dữ liệu không đúng định dạng app cần. [" + code + "]";
            case "NETWORK_IO":
                return "Đường truyền bị gián đoạn khi liên lạc với máy chủ. [" + code + "]";
            default:
                return "Không xử lý được phản hồi máy chủ. Cần kiểm tra mã lỗi. [" + code + "]";
        }
    }
}
