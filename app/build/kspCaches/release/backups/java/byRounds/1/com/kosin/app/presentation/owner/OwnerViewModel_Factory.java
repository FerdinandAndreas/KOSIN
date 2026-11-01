package com.kosin.app.presentation.owner;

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

  public OwnerViewModel_Factory(Provider<PropertyRepository> propertyRepositoryProvider) {
    this.propertyRepositoryProvider = propertyRepositoryProvider;
  }

  @Override
  public OwnerViewModel get() {
    return newInstance(propertyRepositoryProvider.get());
  }

  public static OwnerViewModel_Factory create(
      Provider<PropertyRepository> propertyRepositoryProvider) {
    return new OwnerViewModel_Factory(propertyRepositoryProvider);
  }

  public static OwnerViewModel newInstance(PropertyRepository propertyRepository) {
    return new OwnerViewModel(propertyRepository);
  }
}
