/// Canonical app/repository metadata shown on the About page and used by the
/// in-app update checker.
abstract final class ProjectInfo {
  static const String appName = 'Yuzuriha  Comics';
  static const String repositoryOwner = 'sakurakingfifth-debug';
  static const String repositoryName = 'Yuzuriha_Comics';
  static const String repositorySlug = '$repositoryOwner/$repositoryName';
  static const String repositoryUrl = 'https://github.com/$repositorySlug';
  static const String releasesUrl = '$repositoryUrl/releases';

  /// The update manifest is read from the project's `main` branch. Try the
  /// faster jsDelivr mirror first, then the canonical GitHub raw file.
  static const List<String> updateManifestUrls = [
    'https://cdn.jsdelivr.net/gh/$repositorySlug@main/pubspec.yaml',
    'https://raw.githubusercontent.com/$repositorySlug/main/pubspec.yaml',
  ];
}
