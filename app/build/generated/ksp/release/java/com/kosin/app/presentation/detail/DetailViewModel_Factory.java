package com.kosin.app.presentation.detail;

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
public final class DetailViewModel_Factory implements Factory<DetailViewModel> {
  private final Provider<PropertyRepository> propertyRepositoryProvider;

  public DetailViewModel_Factory(Provider<PropertyRepository> propertyRepositoryProvider) {
    this.propertyRepositoryProvider = propertyRepositoryProvider;
  }

  @Override
  public DetailViewModel get() {
    return newInstance(propertyRepositoryProvider.get());
  }

  public static DetailViewModel_Factory create(
      Provider<PropertyRepository> propertyRepositoryProvider) {
    return new DetailViewModel_Factory(propertyRepositoryProvider);
  }

  public static DetailViewModel newInstance(PropertyRepository propertyRepository) {
    return new DetailViewModel(propertyRepository);
  }
}
