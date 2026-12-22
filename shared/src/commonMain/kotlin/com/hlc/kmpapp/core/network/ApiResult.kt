package com.hlc.kmpapp.core.network

/** 一次接口调用的结果。调用方不接触异常，提示口径见登录 PRD。 */
internal sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    /**
     * 服务端返回了失败，或响应无法识别。
     *
     * @property code 业务码；没有业务码时为 null。
     * @property message 给用户看的原因；为 null 时用通用失败提示。
     */
    data class Failure(val code: Int?, val message: String?) : ApiResult<Nothing>

    /** 没连上、超时，或本构建没有配置服务器地址。 */
    data object NetworkError : ApiResult<Nothing>
}

internal inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Failure -> this
    ApiResult.NetworkError -> ApiResult.NetworkError
}
