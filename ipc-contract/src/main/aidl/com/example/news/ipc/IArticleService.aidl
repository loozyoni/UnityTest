package com.example.news.ipc;

import com.example.news.ipc.FilterCriteria;
import com.example.news.ipc.IArticlesCallback;

/**
 * The single entry point exposed by the backend app over Binder.
 *
 * The interface is intentionally tiny:
 *  - getApiVersion() is a synchronous, side-effect-free handshake so the
 *    caller can negotiate features without a round-trip to a callback.
 *  - getArticles(...) is asynchronous (callback-based) so the backend can
 *    parse / filter off the binder thread without blocking the caller's
 *    main thread; a UI-side coroutines wrapper turns it into a suspend
 *    function.
 */
interface IArticleService {

    /**
     * Returns the contract version the backend implements (see
     * com.example.news.ipc.IpcConstants.API_VERSION). Exposed so a UI
     * built against a newer contract can downgrade its feature set
     * gracefully against an older backend.
     */
    int getApiVersion();

    /**
     * Requests articles matching `criteria`. Result is delivered exactly
     * once via `callback`, either as onResult or onError.
     */
    void getArticles(in FilterCriteria criteria, in IArticlesCallback callback);
}
