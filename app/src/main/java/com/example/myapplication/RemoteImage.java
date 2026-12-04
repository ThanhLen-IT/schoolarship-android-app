package com.example.myapplication;

final class RemoteImage {
    private RemoteImage() {}

    static void show(android.widget.ImageView image, String url) {
        show(image, url, R.drawable.ic_profile_placeholder);
    }

    static void show(android.widget.ImageView image, String url, int fallback) {
        Object model = url;
        okhttp3.HttpUrl base = ApiClient.getClient().baseUrl();
        okhttp3.HttpUrl target = url == null ? null : base.resolve(url);
        boolean postImage = target != null && target.scheme().equals(base.scheme())
            && target.host().equals(base.host()) && target.port() == base.port()
            && target.encodedPath().startsWith("/api/posts/images/");
        if (postImage) {
            String token = new TokenManager(image.getContext()).getToken();
            com.bumptech.glide.load.model.LazyHeaders.Builder headers = new com.bumptech.glide.load.model.LazyHeaders.Builder();
            if (token != null && !token.isEmpty()) headers.addHeader("Authorization", "Bearer " + token);
            model = new com.bumptech.glide.load.model.GlideUrl(target.toString(), headers.build());
        }
        com.bumptech.glide.RequestBuilder<android.graphics.drawable.Drawable> request = com.bumptech.glide.Glide.with(image)
            .load(model).placeholder(fallback).error(fallback);
        if (postImage) request = request.diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.NONE).skipMemoryCache(true);
        request.into(image);
    }
}
