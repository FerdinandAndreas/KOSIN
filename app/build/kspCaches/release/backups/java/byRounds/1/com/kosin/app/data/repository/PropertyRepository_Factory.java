package com.kosin.app.data.repository;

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
public final class PropertyRepository_Factory implements Factory<PropertyRepository> {
  private final Provider<SupabaseClient> supabaseClientProvider;

  public PropertyRepository_Factory(Provider<SupabaseClient> supabaseClientProvider) {
    this.supabaseClientProvider = supabaseClientProvider;
  }

  @Override
  public PropertyRepository get() {
    return newInstance(supabaseClientProvider.get());
  }

  public static PropertyRepository_Factory create(Provider<SupabaseClient> supabaseClientProvider) {
    return new PropertyRepository_Factory(supabaseClientProvider);
  }

  public static PropertyRepository newInstance(SupabaseClient supabaseClient) {
    return new PropertyRepository(supabaseClient);
  }
}
