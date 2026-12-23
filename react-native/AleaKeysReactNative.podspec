require 'json'

package = JSON.parse(File.read(File.join(__dir__, 'package.json')))

Pod::Spec.new do |s|
  s.name = 'AleaKeysReactNative'
  s.version = package['version']
  s.summary = package['description']
  s.homepage = package['homepage']
  s.license = package['license']
  s.author = package['author']
  s.source = { git: 'https://github.com/omerinero/AleaKeys.git', tag: s.version.to_s }
  s.platform = :ios, '17.0'
  s.swift_version = '6.0'
  s.source_files = 'ios/**/*.{h,mm,swift}'
  s.private_header_files = 'ios/**/*.h'

  install_modules_dependencies(s)

  # ALEAKEYS_SWIFT_PACKAGE: path of a local copy of the Swift package, to develop both together.
  spm_dependency(s,
    url: ENV['ALEAKEYS_SWIFT_PACKAGE'] || 'https://github.com/omerinero/AleaKeys.git',
    requirement: { kind: 'upToNextMajorVersion', minimumVersion: '1.5.0' },
    products: ['AleaKeys'])
end
