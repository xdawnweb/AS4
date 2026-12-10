module as4_math
    use, intrinsic :: iso_fortran_env, only: real64
    use, intrinsic :: ieee_arithmetic, only: ieee_is_finite
    implicit none
    private
    public :: clamp_unit, interpolate, polygon_area_2d

contains

    pure real(real64) function clamp_unit(value) result(clamped)
        real(real64), intent(in) :: value
        clamped = max(0.0_real64, min(1.0_real64, value))
    end function clamp_unit

    pure real(real64) function interpolate(start_value, end_value, alpha) result(value)
        real(real64), intent(in) :: start_value, end_value, alpha
        value = start_value + (end_value - start_value) * clamp_unit(alpha)
    end function interpolate

    subroutine polygon_area_2d(vertices, area, valid)
        real(real64), intent(in) :: vertices(:, :)
        real(real64), intent(out) :: area
        logical, intent(out) :: valid
        integer :: index, next_index, count
        real(real64) :: twice_area

        if (size(vertices, 1) /= 2 .or. size(vertices, 2) < 3) then
            area = 0.0_real64
            valid = .false.
            return
        end if
        if (.not. all(ieee_is_finite(vertices))) then
            area = 0.0_real64
            valid = .false.
            return
        end if

        count = size(vertices, 2)
        twice_area = 0.0_real64
        do index = 1, count
            next_index = mod(index, count) + 1
            twice_area = twice_area + vertices(1, index) * vertices(2, next_index) &
                - vertices(1, next_index) * vertices(2, index)
        end do
        area = abs(twice_area) * 0.5_real64
        valid = .true.
    end subroutine polygon_area_2d

end module as4_math
