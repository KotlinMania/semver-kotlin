#[cfg(test)]
mod tests {
    use semver::{Version, VersionReq, Comparator, Prerelease, BuildMetadata};

    #[test]
    fn versions_clone_all_components() {
        for text in ["0.0.0", "1.2.3-alpha.1+build.9", "18446744073709551615.2.3-long-prerelease-name.1+long-build-metadata.0001"] {
            let original = Version::parse(text).unwrap();
            let cloned = original.clone();
            assert_eq!(original, cloned);
            assert_eq!(text, cloned.to_string());
            assert_eq!(original.cmp_precedence(&cloned), std::cmp::Ordering::Equal);
        }
    }

    #[test]
    fn comparator_clone_retains_matching() {
        let original = Comparator::parse(">=1.2.3-alpha.1").unwrap();
        let cloned = original.clone();
        assert_eq!(original, cloned);
        for text in ["1.2.3-alpha.0", "1.2.3-alpha.1", "1.2.3", "2.0.0", "2.0.0-alpha.1"] {
            let version = Version::parse(text).unwrap();
            assert_eq!(original.matches(&version), cloned.matches(&version));
        }
    }

    #[test]
    fn requirement_clone_owns_comparators() {
        let mut original = VersionReq { comparators: vec![Comparator::parse(">=1.2.3-alpha.1").unwrap(), Comparator::parse("<2").unwrap()] };
        let cloned = original.clone();
        let spelling = original.to_string();
        original.comparators.clear();
        assert!(original.comparators.is_empty());
        assert_eq!(cloned.comparators.len(), 2);
        assert_eq!(cloned.to_string(), spelling);
        assert!(cloned.matches(&Version::parse("1.5.0").unwrap()));
        assert_eq!(VersionReq::STAR, VersionReq::STAR.clone());
    }

    #[test]
    fn identifier_clones_preserve_values() {
        for text in ["", "alpha.1", "long-identifier-with-multiple.segments.123456789"] {
            let pre = Prerelease::new(text).unwrap();
            let build = BuildMetadata::new(text).unwrap();
            assert_eq!(pre, pre.clone());
            assert_eq!(pre.clone().as_str(), text);
            assert_eq!(build, build.clone());
            assert_eq!(build.clone().as_str(), text);
        }
    }
}

#[cfg(test)]
mod error_quote_tests {
    use semver::{Version, Comparator, VersionReq};

    #[test]
    fn ascii_diagnostic_quote_contract() {
        let fixtures = [
            ('\0', r"'\0'"), ('\t', r"'\t'"), ('\n', r"'\n'"), ('\r', r"'\r'"),
            ('\\', r"'\\'"), ('\'', r"'\''"), ('"', r#"'"'"#),
            ('\u{7}', r"'\u{7}'"), ('\u{7f}', r"'\u{7f}'"),
        ];
        for (ch, quoted) in fixtures {
            let expected = format!("unexpected character {quoted} while parsing major version number");
            assert_eq!(Version::parse(&ch.to_string()).unwrap_err().to_string(), expected);
            assert_eq!(Comparator::parse(&ch.to_string()).unwrap_err().to_string(), expected);
        }
    }

    #[test]
    fn double_quote_in_each_diagnostic_position() {
        for (text, expected) in [
            ("\"", r#"unexpected character '"' while parsing major version number"#),
            ("1\"", r#"unexpected character '"' after major version number"#),
            ("1.\"", r#"unexpected character '"' while parsing minor version number"#),
            ("1.2.\"", r#"unexpected character '"' while parsing patch version number"#),
            ("1.2.3\"", r#"unexpected character '"' after patch version number"#),
        ] {
            assert_eq!(Version::parse(text).unwrap_err().to_string(), expected);
        }
        assert_eq!(VersionReq::parse("1.2.3\"").unwrap_err().to_string(), r#"expected comma after patch version number, found '"'"#);
    }
}
