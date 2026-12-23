/** The texts of the native indicator: the length, and what goes before it after an error. */
export const strings: Record<string, [progress: string, incorrect: string]> = {
  en: ['{length} of {capacity} characters entered', 'Incorrect. {progress}'],
  ar: ['عدد الأحرف المُدخلة: {length} من {capacity}', 'غير صحيح. {progress}'],
  ca: ['{length} de {capacity} caràcters introduïts', 'Incorrecte. {progress}'],
  de: ['{length} von {capacity} Zeichen eingegeben', 'Falsch. {progress}'],
  es: ['{length} de {capacity} caracteres introducidos', 'Incorrecto. {progress}'],
  fr: ['{length} caractères saisis sur {capacity}', 'Incorrect. {progress}'],
  hi: ['{capacity} में से {length} वर्ण डाले गए', 'गलत। {progress}'],
  it: ['{length} caratteri inseriti su {capacity}', 'Non corretto. {progress}'],
  ja: ['{capacity}文字中{length}文字を入力済み', '正しくありません。{progress}'],
  ko: ['{capacity}자 중 {length}자 입력됨', '틀렸습니다. {progress}'],
  nl: ['{length} van {capacity} tekens ingevoerd', 'Onjuist. {progress}'],
  pl: ['Wprowadzone znaki: {length} z {capacity}', 'Nieprawidłowo. {progress}'],
  pt: ['{length} de {capacity} caracteres inseridos', 'Incorreto. {progress}'],
  ru: ['Введено символов: {length} из {capacity}', 'Неверно. {progress}'],
  tr: ['{capacity} karakterden {length} tanesi girildi', 'Yanlış. {progress}'],
  uk: ['Введено символів: {length} з {capacity}', 'Неправильно. {progress}'],
  zh: ['已输入 {length} 个字符，共 {capacity} 个', '错误。{progress}'],
};

/** What screen readers say for the indicator. Languages without translation use English. */
export function indicatorLabel(locale: string, length: number, capacity: number, isError: boolean): string {
  // The Chinese translation is for the simplified script.
  const isTraditionalChinese = /^zh\b.*-(Hant|TW|HK|MO)\b/i.test(locale) && !/-Hans\b/i.test(locale);
  const language = isTraditionalChinese ? 'en' : (locale.split(/[-_]/)[0] ?? 'en').toLowerCase();
  const [progress, incorrect] = (Object.hasOwn(strings, language) ? strings[language] : strings.en)!;
  const text = progress.replace('{length}', String(length)).replace('{capacity}', String(capacity));
  return isError ? incorrect.replace('{progress}', text) : text;
}
