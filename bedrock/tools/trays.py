"""Folding tables for the 2+2 and 2+3 saloons. Dimensions follow art/build.py."""


def add_trays(head, cube, cubes, bones, animations):
    rows = 9 if head else 16
    pitch = (10.99 if head else 16.50) / rows
    groups = ((-1.47, -.46, 2), (.46, 1.47, 2)) if head else (
        (-1.48, -.576, 2), (.183, 1.48, 3))
    # The only rideable seat in a given car is the aisle seat on the pair.
    # Its tray is mounted on the seat one row in front of that rider.
    selected = 7 if head else 9
    for row in range(rows):
        z = -8.26 + pitch * row + .076
        # Keep the latch inside the first row's end partition.
        if row == 0:
            z += .016
        for left, right, count in groups:
            for col in range(count):
                x = left + (right - left) * (col + .5) / count
                active = row == selected and left < 0 and col == 1
                _tray(x, z, active, cube, cubes, bones, animations)


def _tray(x, z, active, cube, body, bones, animations):
    y = 1.821

    def pivot(dy):
        return [round(x * 16, 5), round((y + dy) * 16, 5), round(-z * 16, 5)]

    def part(a, b, c, A, B, C, color, angle=0):
        p = cube([x + a, y + b, z + c, x + A, y + B, z + C, color])
        if angle:
            p.update(pivot=pivot(0), rotation=[angle, 0, 0])
        return p

    # The two metal stays connect the hinge to the seat's lower shell.
    for side in (-.18, .18):
        body.append(part(side-.009, -.337, -.013, side+.009, .013, .013,
                         'aeb2b2', -22))
    body.append(part(-.025, .249, -.038, .025, .287, .073, '727679'))
    latch = part(-.009, .228, -.053, .009, .278, -.037, 'd6d5cf')
    if not active:
        # Distant seats need no moving bones or hidden cup detail.
        body.extend([latch, part(-.171, 0, -.0105, .171, .247, .0105,
                                 'd6d5cf', -6)])
        return

    for side in (-.18, .18):
        body.append(part(side-.014, -.007, -.007, side+.014, .007, .007, '535b64'))

    # In the folded pose the top laminate faces the seatback (+Z local).
    # Cut the cup pocket through the laminate only, exposing a darker base.
    leaf = [part(-.171, 0, -.0105, .171, .247, .0045, 'b1b4b0'),
            part(-.167, .003, .0045, .167, .037, .0105, 'e2ded7'),
            part(-.167, .105, .0045, .167, .243, .0105, 'e2ded7')]
    for lo, hi, radius in ((.037, .046, .021), (.046, .056, .029),
                           (.056, .086, .034), (.086, .096, .029),
                           (.096, .105, .021)):
        for left, right in ((-.167, -.099-radius), (-.099+radius, .167)):
            leaf.append(part(left, lo, .0045, right, hi, .0105, 'e2ded7'))
    # A small instruction decal and its coloured header stay on the underside.
    leaf.append(part(-.121, .130, -.0116, -.036, .169, -.0105, 'faf9ec'))
    leaf.append(part(-.117, .158, -.012, -.052, .164, -.0116, 'd69144'))

    # Bedrock negates local Z. Negative X rotation lowers the free edge toward
    # the rider. The catch clears the leaf first and closes last on reversal.
    q = "query.property('h380:tray')"
    bones.append({'name': 'tray_leaf', 'pivot': pivot(0), 'cubes': leaf})
    animations['tray_leaf'] = {
        'rotation': [f'-6.0 - 84.0 * math.clamp(({q} - 0.25) / 0.75, 0.0, 1.0)', 0, 0]}
    bones.append({'name': 'tray_latch', 'pivot': pivot(.268), 'cubes': [latch]})
    animations['tray_latch'] = {
        'rotation': [0, 0, f'90.0 * math.clamp({q} / 0.25, 0.0, 1.0)']}
