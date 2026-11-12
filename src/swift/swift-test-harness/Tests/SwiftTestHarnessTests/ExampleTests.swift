import Testing
import Semver

@Suite("Semver Requirement Export Tests")
struct SemverRequirementExportTests {
    @Test("Default requirement matches stable versions and displays a wildcard")
    func wildcardRequirement() {
        let requirement = VersionReq()
        let version = Version.Companion.shared.new(major: 7, minor: 8, patch: 9)
        #expect(requirement.comparators.isEmpty)
        #expect(requirement.toString() == "*")
        #expect(requirement.matches(version: version))
    }
}
