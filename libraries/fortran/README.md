# AS4 Fortran Math

This optional Fortran library provides small numeric helpers for AS4 host
tools: unit-interval clamping, interpolation, and 2D polygon area. It is
independent of the AS4 compiler/runtime.

With GNU Fortran, compile and run its focused test from the repository root:

```sh
gfortran -std=f2008 -Wall -Wextra -Werror \
  libraries/fortran/src/as4_math.f90 \
  libraries/fortran/test/test_as4_math.f90 -o /tmp/as4-fortran-test
/tmp/as4-fortran-test
```
