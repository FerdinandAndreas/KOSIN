package com.kosin.app.presentation.owner;

import com.kosin.app.data.local.SessionManager;
import com.kosin.app.data.repository.PropertyRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class OwnerViewModel_Factory implements Factory<OwnerViewModel> {
  private final Provider<PropertyRepository> propertyRepositoryProvider;

  private final Provider<SessionManager> sessionManagerProvider;

  public OwnerViewModel_Factory(Provider<PropertyRepository> propertyRepositoryProvider,
      Provider<SessionManager> sessionManagerProvider) {
    this.propertyRepositoryProvider = propertyRepositoryProvider;
    this.sessionManagerProvider = sessionManagerProvider;
  }

  @Override
  public OwnerViewModel get() {
    return newInstance(propertyRepositoryProvider.get(), sessionManagerProvider.get());
  }

  public static OwnerViewModel_Factory create(
      Provider<PropertyRepository> propertyRepositoryProvider,
      Provider<SessionManager> sessionManagerProvider) {
    return new OwnerViewModel_Factory(propertyRepositoryProvider, sessionManagerProvider);
  }

  public static OwnerViewModel newInstance(PropertyRepository propertyRepository,
      SessionManager sessionManager) {
    return new OwnerViewModel(propertyRepository, sessionManager);
  }
}
