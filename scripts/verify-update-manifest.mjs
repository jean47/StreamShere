#!/usr/bin/env node
// Vérifie que le manifeste de mise à jour désigne bien le binaire produit par le run.
// Le hash publié vit dans SHA256SUMS.txt, attaché à la même release : il ne peut pas
// se désynchroniser du binaire, contrairement à une valeur recopiée à la main.
import { readFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { fileURLToPath } from 'node:url'

const REPO = 'jean47/StreamShere'
const VERSION = /^\d+(\.\d+){1,3}$/

export function expectedApkUrl(version) {
  return `https://github.com/${REPO}/releases/download/android-v${version}/StreamShere-${version}.apk`
}

export function sha256OfBuffer(buffer) {
  return createHash('sha256').update(buffer).digest('hex')
}

export function sha256OfFile(path) {
  return sha256OfBuffer(readFileSync(path))
}

/** Extrait l'empreinte d'un fichier `sha256sum` classique. */
export function parseSums(text, filename) {
  for (const line of text.split(/\r?\n/)) {
    const match = /^([0-9a-fA-F]{64})\s+\*?(.+)$/.exec(line.trim())
    if (match && match[2] === filename) return match[1].toLowerCase()
  }
  return null
}

export function verifyManifest({ manifest, version, versionCode, apkSha256, sums }) {
  const errors = []
  if (!VERSION.test(String(version ?? ''))) errors.push(`version attendue invalide : ${version}`)
  if (manifest?.version !== version) {
    errors.push(`le manifeste annonce ${manifest?.version}, le build est ${version}`)
  }
  if (versionCode !== undefined && manifest?.versionCode !== versionCode) {
    errors.push(`le manifeste annonce versionCode ${manifest?.versionCode}, le build est ${versionCode}`)
  }
  const url = expectedApkUrl(version)
  if (manifest?.apkUrl !== url) {
    errors.push(`apkUrl ne désigne pas la release attendue : ${manifest?.apkUrl}`)
  }
  if (manifest?.sha256 !== undefined) {
    if (!apkSha256) errors.push('le manifeste porte un sha256 : l\'APK est nécessaire pour le vérifier')
    else if (String(manifest.sha256).toLowerCase() !== apkSha256.toLowerCase()) {
      errors.push('le sha256 du manifeste ne correspond pas à l\'APK produit')
    }
  }
  if (sums !== undefined) {
    if (apkSha256 === undefined) errors.push('SHA256SUMS.txt ne peut pas être vérifié sans l\'APK')
    else if (sums === null) errors.push('SHA256SUMS.txt ne contient pas l\'APK attendu')
    else if (sums.toLowerCase() !== apkSha256.toLowerCase()) {
      errors.push('SHA256SUMS.txt ne correspond pas à l\'APK produit')
    }
  }
  return { ok: errors.length === 0, errors }
}

function argument(name, required = true) {
  const index = process.argv.indexOf(`--${name}`)
  if (index === -1) {
    if (required) {
      console.error(`::error::argument --${name} manquant`)
      process.exit(1)
    }
    return undefined
  }
  return process.argv[index + 1]
}

function main() {
  const manifestPath = argument('manifest')
  const version = argument('version')
  const versionCode = argument('version-code', false)
  const apkPath = argument('apk', false)
  const sumsPath = argument('sums', false)

  const manifest = JSON.parse(readFileSync(manifestPath, 'utf8'))
  const apkSha256 = apkPath ? sha256OfFile(apkPath) : undefined
  const sums = sumsPath ? parseSums(readFileSync(sumsPath, 'utf8'), `StreamShere-${version}.apk`) : undefined

  const { ok, errors } = verifyManifest({
    manifest,
    version,
    versionCode: versionCode === undefined ? undefined : Number(versionCode),
    apkSha256,
    sums
  })

  if (!ok) {
    for (const error of errors) console.error(`::error::${error}`)
    process.exit(1)
  }
  console.log(`manifeste cohérent : version ${version}, empreinte ${apkSha256 ?? 'non vérifiée sur disque'}`)
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main()
