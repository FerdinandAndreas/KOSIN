package com.kosin.app.presentation.favorite;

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
public final class FavoriteViewModel_Factory implements Factory<FavoriteViewModel> {
  private final Provider<PropertyRepository> propertyRepositoryProvider;

  public FavoriteViewModel_Factory(Provider<PropertyRepository> propertyRepositoryProvider) {
    this.propertyRepositoryProvider = propertyRepositoryProvider;
  }

  @Override
  public FavoriteViewModel get() {
    return newInstance(propertyRepositoryProvider.get());
  }

  public static FavoriteViewModel_Factory create(
      Provider<PropertyRepository> propertyRepositoryProvider) {
    return new FavoriteViewModel_Factory(propertyRepositoryProvider);
  }

  public static FavoriteViewModel newInstance(PropertyRepository propertyRepository) {
    return new FavoriteViewModel(propertyRepository);
  }
}
