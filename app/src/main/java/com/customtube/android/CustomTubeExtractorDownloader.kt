/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.customtube.android

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.net.HttpURLConnection
import java.net.URL

/**
 * Small HttpURLConnection-backed downloader adapter for NewPipe Extractor.
 * All extraction work is invoked from Dispatchers.IO by NewPipeStreamResolver.
 */
internal class CustomTubeExtractorDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod().uppercase()
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("User-Agent", NewPipeStreamResolver.USER_AGENT)
        }

        return try {
            request.headers().forEach { (name, values) ->
                values.forEach { value -> connection.addRequestProperty(name, value) }
            }

            request.dataToSend()?.let { body ->
                connection.doOutput = true
                connection.outputStream.use { output -> output.write(body) }
            }

            val status = connection.responseCode
            val responseBody = if (request.httpMethod().equals("HEAD", ignoreCase = true)) {
                ""
            } else {
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }

            val responseHeaders = LinkedHashMap<String, List<String>>()
            connection.headerFields.forEach { (name, values) ->
                if (!name.isNullOrBlank() && values != null) responseHeaders[name] = values
            }

            Response(
                status,
                connection.responseMessage.orEmpty(),
                responseHeaders,
                responseBody,
                connection.url.toString()
            )
        } finally {
            connection.disconnect()
        }
    }
}
