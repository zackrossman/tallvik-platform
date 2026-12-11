from app import tools


def test_every_spec_has_a_handler():
    assert {spec["name"] for spec in tools.TOOL_SPECS} == set(tools.HANDLERS)
