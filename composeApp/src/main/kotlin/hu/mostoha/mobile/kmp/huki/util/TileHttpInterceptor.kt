package hu.mostoha.mobile.kmp.huki.util

import co.touchlab.kermit.Logger
import com.mapbox.bindgen.ExpectedFactory
import com.mapbox.common.HttpRequest
import com.mapbox.common.HttpRequestOrResponse
import com.mapbox.common.HttpResponse
import com.mapbox.common.HttpResponseData
import com.mapbox.common.HttpServiceInterceptorInterface
import com.mapbox.common.HttpServiceInterceptorRequestContinuation
import com.mapbox.common.HttpServiceInterceptorResponseContinuation
import hu.mostoha.mobile.kmp.huki.repository.StoredTileIndex

/**
 * Sees every Mapbox HTTP request: each one must reach its continuation, or map loading stalls.
 */
class TileHttpInterceptor(private val storedTileIndex: StoredTileIndex) : HttpServiceInterceptorInterface {
    override fun onRequest(request: HttpRequest, continuation: HttpServiceInterceptorRequestContinuation) {
        // The offline file:// source draws this tile, so the network source must not draw it again
        if (storedTileIndex.isStoredTileUrl(request.url)) {
            val response = localResponse(
                request = request,
                headers = EmptyTileResponse.headers,
                code = EmptyTileResponse.CODE,
                data = EmptyTileResponse.pngBytes,
            )
            continuation.run(HttpRequestOrResponse(response))
            return
        }
        if (HikingOfflineStyle.isStyleUrl(request.url)) {
            val response = localResponse(
                request = request,
                headers = HikingOfflineStyle.headers,
                code = HikingOfflineStyle.CODE,
                data = HikingOfflineStyle.json.encodeToByteArray(),
            )
            continuation.run(HttpRequestOrResponse(response))
            return
        }
        EmptyTileResponse.headersWithoutPlaceholderValidators(request.headers)?.let { request.headers = HashMap(it) }
        TileUserAgentPolicy.headersWithUserAgent(request.url, request.headers)?.let { request.headers = HashMap(it) }
        continuation.run(HttpRequestOrResponse(request))
    }

    override fun onResponse(response: HttpResponse, continuation: HttpServiceInterceptorResponseContinuation) {
        val result = runCatching { response.withOverlayCacheControl() }
            .onFailure { Logger.e(it) { "Map: Failed to apply overlay tile cache headers." } }
            .getOrDefault(response)
        continuation.run(result)
    }

    private fun localResponse(
        request: HttpRequest,
        headers: Map<String, String>,
        code: Int,
        data: ByteArray,
    ): HttpResponse =
        HttpResponse(0L, request, ExpectedFactory.createValue(HttpResponseData(HashMap(headers), code, data)))

    private fun HttpResponse.withOverlayCacheControl(): HttpResponse {
        val data = result.value ?: return this
        val headers = OverlayTileCachePolicy.headersWithCacheControl(request.url, data.code, data.headers)
            ?: return this
        return HttpResponse(
            requestId,
            request,
            ExpectedFactory.createValue(HttpResponseData(HashMap(headers), data.code, data.data)),
        )
    }
}
