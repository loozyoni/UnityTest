package com.example.news.ipc;

import com.example.news.ipc.ArticlesResponse;

/**
 * Asynchronous callback handed to the backend on every getArticles() call.
 *
 * Methods are oneway: the backend never blocks on the caller's UI thread,
 * and a slow caller cannot stall the binder thread pool inside the backend
 * process.
 */
interface IArticlesCallback {

    /** Delivered on success. */
    oneway void onResult(in ArticlesResponse response);

    /**
     * Delivered on failure. `code` is a value from
     * com.example.news.ipc.ErrorCode; unknown values must be treated as
     * UNKNOWN by the caller for forward-compat.
     */
    oneway void onError(int code, String message);
}
