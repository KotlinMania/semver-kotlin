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
