PLATFORMS = new Set ['windows', 'macos', 'linux', 'android']
ARCHITECTURES = new Set ['x64', 'arm64', 'arm32']
FORMATS = new Set ['as4', 'swc', 'fxpl', 'swf', 'swz', 'air']

validateBuildArtifact = (artifact) ->
  unless artifact? and typeof artifact is 'object'
    throw new TypeError 'Build artifact must be an object'
  { platform, architecture, format, output } = artifact
  unless PLATFORMS.has platform
    throw new TypeError "Unsupported build platform: #{platform}"
  unless ARCHITECTURES.has architecture
    throw new TypeError "Unsupported build architecture: #{architecture}"
  unless FORMATS.has format
    throw new TypeError "Unsupported AS4 artifact format: #{format}"
  unless typeof output is 'string' and output.length > 0 and output.indexOf('\\') is -1
    throw new TypeError 'Output must be a non-empty relative POSIX path'
  segments = output.split '/'
  if output[0] is '/' or segments.some((segment) -> segment is '' or segment is '.' or segment is '..')
    throw new TypeError 'Output path must not be absolute or contain empty, dot, or parent segments'
  Object.freeze { platform, architecture, format, output }

validateBuildPlan = (artifacts) ->
  unless Array.isArray artifacts
    throw new TypeError 'Build plan must be an array'
  outputs = new Set()
  result = artifacts.map (artifact) ->
    item = validateBuildArtifact artifact
    key = item.output.toLowerCase()
    if outputs.has key
      throw new TypeError "Duplicate output path: #{item.output}"
    outputs.add key
    item
  Object.freeze result

module.exports = { validateBuildArtifact, validateBuildPlan }
