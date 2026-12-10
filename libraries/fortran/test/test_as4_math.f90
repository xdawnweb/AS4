program test_as4_math
    use, intrinsic :: iso_fortran_env, only: real64
    use as4_math
    implicit none
    real(real64) :: square(2, 4), area
    logical :: valid

    square(:, 1) = [0.0_real64, 0.0_real64]
    square(:, 2) = [2.0_real64, 0.0_real64]
    square(:, 3) = [2.0_real64, 2.0_real64]
    square(:, 4) = [0.0_real64, 2.0_real64]

    if (abs(clamp_unit(-1.0_real64)) > 1.0e-12_real64) error stop "lower clamp failed"
    if (abs(clamp_unit(2.0_real64) - 1.0_real64) > 1.0e-12_real64) error stop "upper clamp failed"
    if (abs(interpolate(10.0_real64, 20.0_real64, 0.5_real64) - 15.0_real64) > 1.0e-12_real64) then
        error stop "interpolation failed"
    end if
    call polygon_area_2d(square, area, valid)
    if (.not. valid .or. abs(area - 4.0_real64) > 1.0e-12_real64) error stop "polygon area failed"
    call polygon_area_2d(reshape([0.0_real64, 1.0_real64], [1, 2]), area, valid)
    if (valid) error stop "invalid polygon was accepted"
    print *, "Fortran AS4 math tests passed."
end program test_as4_math
