import MapboxCommon
import Shared

/// Sees every Mapbox HTTP request: each one must reach its continuation, or map loading stalls.
final class TileHttpInterceptor: HttpServiceInterceptorInterface {
    private static let emptyTileData = emptyTilePngData() as Data

    private let storedTileIndex: StoredTileIndex

    init(storedTileIndex: StoredTileIndex) {
        self.storedTileIndex = storedTileIndex
    }

    func onRequest(
        for request: HttpRequest,
        continuation: @escaping HttpServiceInterceptorRequestContinuation
    ) {
        // The offline file:// source draws this tile, so the network source must not draw it again
        if storedTileIndex.isStoredTileUrl(url: request.url) {
            continuation(HttpRequestOrResponse.fromHttpResponse(localResponse(
                request,
                headers: EmptyTileResponse.shared.headers,
                code: EmptyTileResponse.shared.CODE,
                data: Self.emptyTileData
            )))
            return
        }
        if HikingOfflineStyle.shared.isStyleUrl(url: request.url) {
            continuation(HttpRequestOrResponse.fromHttpResponse(localResponse(
                request,
                headers: HikingOfflineStyle.shared.headers,
                code: HikingOfflineStyle.shared.CODE,
                data: Data(HikingOfflineStyle.shared.json.utf8)
            )))
            return
        }
        if let headers = EmptyTileResponse.shared.headersWithoutPlaceholderValidators(headers: request.headers) {
            request.headers = headers
        }
        if let headers = TileUserAgentPolicy.shared.headersWithUserAgent(url: request.url, headers: request.headers) {
            request.headers = headers
        }
        continuation(HttpRequestOrResponse.fromHttpRequest(request))
    }

    func onResponse(
        for response: HttpResponse,
        continuation: @escaping HttpServiceInterceptorResponseContinuation
    ) {
        continuation(withOverlayCacheControl(response))
    }

    private func localResponse(
        _ request: HttpRequest,
        headers: [String: String],
        code: Int32,
        data: Data
    ) -> HttpResponse {
        let data = HttpResponseData(headers: headers, code: code, data: data)
        return HttpResponse(identifier: 0, request: request, result: .success(data))
    }

    private func withOverlayCacheControl(_ response: HttpResponse) -> HttpResponse {
        guard case .success(let data) = response.result,
              let headers = OverlayTileCachePolicy.shared.headersWithCacheControl(
                url: response.request.url,
                code: data.code,
                headers: data.headers
              )
        else {
            return response
        }
        return HttpResponse(
            identifier: response.requestId,
            request: response.request,
            result: .success(HttpResponseData(headers: headers, code: data.code, data: data.data))
        )
    }
}
