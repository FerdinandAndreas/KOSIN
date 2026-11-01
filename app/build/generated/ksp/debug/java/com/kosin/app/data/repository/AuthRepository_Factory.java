package com.kosin.app.data.repository;

import com.kosin.app.data.local.SessionManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import io.github.jan.supabase.SupabaseClient;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class AuthRepository_Factory implements Factory<AuthRepository> {
  private final Provider<SupabaseClient> supabaseClientProvider;

  private final Provider<SessionManager> sessionManagerProvider;

  public AuthRepository_Factory(Provider<SupabaseClient> supabaseClientProvider,
      Provider<SessionManager> sessionManagerProvider) {
    this.supabaseClientProvider = supabaseClientProvider;
    this.sessionManagerProvider = sessionManagerProvider;
  }

  @Override
  public AuthRepository get() {
    return newInstance(supabaseClientProvider.get(), sessionManagerProvider.get());
  }

  public static AuthRepository_Factory create(Provider<SupabaseClient> supabaseClientProvider,
      Provider<SessionManager> sessionManagerProvider) {
    return new AuthRepository_Factory(supabaseClientProvider, sessionManagerProvider);
  }

  public static AuthRepository newInstance(SupabaseClient supabaseClient,
      SessionManager sessionManager) {
    return new AuthRepository(supabaseClient, sessionManager);
  }
}
