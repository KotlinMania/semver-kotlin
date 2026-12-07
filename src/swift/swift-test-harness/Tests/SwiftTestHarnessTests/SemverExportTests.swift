import Testing
import Semver

@Suite("Semver Swift Export Tests")
struct SemverExportTests {
    @Test("Constructed version retains its components and display")
    func versionComponentsAndDisplay() {
        let version = Version.Companion.shared.new(major: 1, minor: 2, patch: 3)
        #expect(version.major == 1)
        #expect(version.minor == 2)
        #expect(version.patch == 3)
        #expect(version.toString() == "1.2.3")
    }

    @Test("Version precedence orders patch, minor, and major components")
    func versionPrecedence() {
        let base = Version.Companion.shared.new(major: 1, minor: 2, patch: 3)
        let patch = Version.Companion.shared.new(major: 1, minor: 2, patch: 4)
        let minor = Version.Companion.shared.new(major: 1, minor: 3, patch: 0)
        let major = Version.Companion.shared.new(major: 2, minor: 0, patch: 0)
        #expect(base.cmpPrecedence(other: patch) < 0)
        #expect(patch.cmpPrecedence(other: minor) < 0)
        #expect(minor.cmpPrecedence(other: major) < 0)
        #expect(base.cmpPrecedence(other: base) == 0)
    }

    @Test("Default requirement matches stable versions and displays a wildcard")
    func wildcardRequirement() {
        let requirement = VersionReq()
        let version = Version.Companion.shared.new(major: 7, minor: 8, patch: 9)
        #expect(requirement.comparators.isEmpty)
        #expect(requirement.toString() == "*")
        #expect(requirement.matches(version: version))
    }

    @Test("Clone produces independent equal values for Version and VersionReq")
    func cloneParity() {
        let version = Version.Companion.shared.new(major: 2, minor: 4, patch: 1)
        let clonedVersion = version.clone()
        #expect(version == clonedVersion)
        #expect(clonedVersion.toString() == "2.4.1")

        let requirement = VersionReq()
        let clonedReq = requirement.clone()
        #expect(requirement == clonedReq)
        #expect(clonedReq.matches(version: clonedVersion))
    }
}
