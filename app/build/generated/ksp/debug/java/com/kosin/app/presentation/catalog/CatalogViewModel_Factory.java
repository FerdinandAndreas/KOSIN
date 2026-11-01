package com.kosin.app.presentation.catalog;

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
public final class CatalogViewModel_Factory implements Factory<CatalogViewModel> {
  private final Provider<PropertyRepository> propertyRepositoryProvider;

  public CatalogViewModel_Factory(Provider<PropertyRepository> propertyRepositoryProvider) {
    this.propertyRepositoryProvider = propertyRepositoryProvider;
  }

  @Override
  public CatalogViewModel get() {
    return newInstance(propertyRepositoryProvider.get());
  }

  public static CatalogViewModel_Factory create(
      Provider<PropertyRepository> propertyRepositoryProvider) {
    return new CatalogViewModel_Factory(propertyRepositoryProvider);
  }

  public static CatalogViewModel newInstance(PropertyRepository propertyRepository) {
    return new CatalogViewModel(propertyRepository);
  }
}
