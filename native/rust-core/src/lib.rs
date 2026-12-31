use jni::objects::{JObject, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;
use std::panic::{catch_unwind, AssertUnwindSafe};

const NATIVE_API_VERSION: jint = 1;

/// Mirrors MultiLangLexiconStore.normalizeKey for French, German and Spanish.
///
/// The caller supplies an already-lowercased string, matching the Kotlin contract.
/// Unknown characters are retained instead of being discarded.
fn normalize_european_key(input: &str) -> String {
    let mut output = String::with_capacity(input.len());

    for character in input.chars() {
        match character {
            'à' | 'á' | 'â' | 'ä' | 'ã' | 'å' => output.push('a'),
            'ç' => output.push('c'),
            'è' | 'é' | 'ê' | 'ë' => output.push('e'),
            'ì' | 'í' | 'î' | 'ï' => output.push('i'),
            'ñ' => output.push('n'),
            'ò' | 'ó' | 'ô' | 'ö' | 'õ' => output.push('o'),
            'ù' | 'ú' | 'û' | 'ü' => output.push('u'),
            'ý' | 'ÿ' => output.push('y'),
            'ß' => output.push_str("ss"),
            'œ' => output.push_str("oe"),
            'æ' => output.push_str("ae"),
            other => output.push(other),
        }
    }

    output
}

#[no_mangle]
pub extern "system" fn Java_com_example_engine_RustNativeBridge_nativeAbiVersion(
    _env: JNIEnv<'_>,
    _this: JObject<'_>,
) -> jint {
    NATIVE_API_VERSION
}

#[no_mangle]
pub extern "system" fn Java_com_example_engine_RustNativeBridge_nativeNormalizeEuropeanKey(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    value: JString<'_>,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let input: String = match env.get_string(&value) {
            Ok(value) => value.into(),
            Err(_) => {
                let _ = env.exception_clear();
                return std::ptr::null_mut();
            }
        };

        match env.new_string(normalize_european_key(&input)) {
            Ok(value) => value.into_raw(),
            Err(_) => {
                let _ = env.exception_clear();
                std::ptr::null_mut()
            }
        }
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[cfg(test)]
mod tests {
    use super::normalize_european_key;

    #[test]
    fn keeps_ascii_input_unchanged() {
        assert_eq!(normalize_european_key("plain text 123"), "plain text 123");
    }

    #[test]
    fn folds_supported_french_and_spanish_accents() {
        assert_eq!(
            normalize_european_key("français mañana pingüino corazón"),
            "francais manana pinguino corazon"
        );
    }

    #[test]
    fn folds_german_umlauts_and_sharp_s() {
        assert_eq!(
            normalize_european_key("straße für große öl"),
            "strasse fur grosse ol"
        );
    }

    #[test]
    fn expands_ligatures_without_dropping_surrounding_text() {
        assert_eq!(normalize_european_key("cœur æther"), "coeur aether");
    }

    #[test]
    fn preserves_empty_input_and_unmapped_unicode() {
        assert_eq!(normalize_european_key(""), "");
        assert_eq!(
            normalize_european_key("東京 🙂 e\u{301}"),
            "東京 🙂 e\u{301}"
        );
    }
}
