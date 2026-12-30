package pl.slaszu.blog.infrastructure

import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.auth.oauth2.StoredCredential
import com.google.api.client.auth.oauth2.TokenErrorResponse
import com.google.api.client.auth.oauth2.TokenResponse
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse
import com.google.api.client.googleapis.json.GoogleJsonError
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.HttpHeaders
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.store.FileDataStoreFactory
import com.google.api.services.blogger.Blogger
import com.google.api.services.blogger.BloggerRequest
import com.google.api.services.blogger.BloggerScopes
import com.google.api.services.blogger.model.Post
import org.springframework.aot.hint.MemberCategory
import org.springframework.aot.hint.RuntimeHints
import org.springframework.aot.hint.RuntimeHintsRegistrar
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.ImportRuntimeHints
import org.springframework.context.annotation.Primary
import pl.slaszu.blog.domain.BlogClient
import pl.slaszu.blog.domain.PostSignal
import pl.slaszu.shared_kernel.domain.StockAnalyzerParams
import java.io.File


@ConfigurationProperties(prefix = "blogger-google-api-oauth")
data class BloggerConfig(
    val tokenStorageDir: String,
    val credentialFileJson: String,
    val blogId: String
)

@Configuration
@ImportRuntimeHints(BloggerRuntimeHints::class)
class BloggerConfiguration {

    val jsonFactory = GsonFactory()
    val httpTransport = NetHttpTransport()

    @Bean
    @Primary
    fun getClient(
        stockAnalyzerParams: StockAnalyzerParams,
        bloggerClient: BloggerClient,
        localClient: LocalClient,
    ): BlogClient {
        return if (stockAnalyzerParams.env == "prod") {
            bloggerClient
        } else {
            localClient
        }
    }

    @Bean
    fun getPreparedBloggerObject(
        stockAnalyzerParams: StockAnalyzerParams,
        bloggerConfig: BloggerConfig
    ): Blogger {
        if (stockAnalyzerParams.env != "prod") {
            return Blogger.Builder(httpTransport, jsonFactory, null)
                .setApplicationName("Blogger-PostsInsert-Snippet/1.0")
                .build()
        }

        val credential = this.getCredentials(bloggerConfig)
        return Blogger.Builder(httpTransport, jsonFactory, credential)
            .setApplicationName("Blogger-PostsInsert-Snippet/1.0")
            .build()
    }

    private fun getCredentials(bloggerConfig: BloggerConfig): Credential {

        // Load client secrets.
        val clientSecrets = GoogleClientSecrets.load(
            GsonFactory(),
            File(bloggerConfig.credentialFileJson).reader()
        )

        // Build flow and trigger user authorization request.
        val flow = GoogleAuthorizationCodeFlow.Builder(
            httpTransport, jsonFactory, clientSecrets, listOf(BloggerScopes.BLOGGER)
        )
            .setDataStoreFactory(
                FileDataStoreFactory(File(bloggerConfig.tokenStorageDir))
            )
            .setAccessType("offline")
            .build()

        val receiver = LocalServerReceiver.Builder().setPort(8888).build()

        val credential = AuthorizationCodeInstalledApp(flow, receiver).authorize("user")
        //returns an authorized Credential object.
        return credential
    }

}

class BloggerRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        val reflectionClasses = listOf(
            GoogleClientSecrets::class.java,
            GoogleClientSecrets.Details::class.java,
            TokenResponse::class.java,
            TokenErrorResponse::class.java,
            GoogleTokenResponse::class.java,
            GoogleJsonResponseException::class.java,
            GoogleJsonError::class.java,
            GoogleJsonError.ErrorInfo::class.java,
            StoredCredential::class.java,
            Post::class.java,
            Post.Author::class.java,
            Post.Blog::class.java,
            Post.Images::class.java,
            Post.Location::class.java,
            Post.Replies::class.java,
            // Google API Client reads @Key fields (e.g. blogId) reflectively via ClassInfo when expanding URI templates.
            BloggerRequest::class.java,
            Blogger.Posts.Insert::class.java,
            // Mustache resolves these Kotlin properties reflectively in the native image.
            PostContent::class.java,
            PostSignal::class.java,
        )

        reflectionClasses.forEach { clazz ->
            hints.reflection().registerType(
                clazz,
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.DECLARED_FIELDS,
                MemberCategory.ACCESS_DECLARED_FIELDS,
                MemberCategory.INVOKE_DECLARED_METHODS,
                MemberCategory.INVOKE_PUBLIC_METHODS,
            )
        }

        // Google API Client's GenericData copies HttpHeaders through reflective field access.
        hints.reflection().registerType(
            HttpHeaders::class.java,
            MemberCategory.ACCESS_DECLARED_FIELDS,
        )

        listOf(
            StoredCredential::class.java,
            java.util.HashMap::class.java,
            java.lang.Long::class.java,
            java.lang.Number::class.java,
            ByteArray::class.java,
        ).forEach { hints.serialization().registerType(it) }
    }
}
