/**
 * The URL the dev server serves a file outside web/ at.
 *
 * Why: a Windows path has no leading slash and uses backslashes, and Vite answers /@fsC:\… with the app's index.html.
 *
 * @param {string} file the file's absolute path, which may carry a query.
 */
export function devServerFileUrl(file) {
  return `/@fs/${file.replaceAll('\\', '/').replace(/^\/+/, '')}`
}
